package app.notchess.core.play

import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.Accuracy
import app.notchess.core.coach.Brilliance
import app.notchess.core.coach.AdaptiveOpponent
import app.notchess.core.coach.Candidate
import app.notchess.core.coach.CoachText
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.MoveJudge
import app.notchess.core.coach.MoveJudgement
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.coach.TextPart
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.StopSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/** Settings of a game against the engine. */
data class GameConfig(
    val playerSide: Side,
    val opponentElo: Int,
    val coachEnabled: Boolean = true,
    /** Starting position, null for the standard initial position. */
    val startFen: String? = null,
)

/** What is happening in the game right now. */
enum class Phase {
    /** The engine is starting. */
    STARTING,

    /** The player's turn. */
    PLAYER_TURN,

    /** The coach is analysing the player's move. */
    JUDGING,

    /** The coach stops on a mistake: retry or continue. */
    FEEDBACK,

    /** Stockfish is thinking. */
    OPPONENT_TURN,

    /** Game over. */
    OVER,

    /** The engine could not start or has stopped. */
    ENGINE_ERROR,
}

/**
 * The coach's feedback on the player's last move. It keeps the positions, not the
 * texts: the screen writes them in the player's language when it shows them.
 */
data class Feedback(
    /** Index of the judged move in the move list. */
    val ply: Int,
    val judgement: MoveJudgement,
    /** Position before the judged move. */
    val before: Position,
    /** Position after the judged move (the opponent is to move). */
    val after: Position,
    /** Evaluation before the move, from the player's point of view. */
    val scoreBefore: Score,
    /** True while the coach waits for the player to retry the move or continue. */
    val pausing: Boolean,
    /** True once the opponent has replied: the arrows no longer apply. */
    val stale: Boolean = false,
) {
    val quality: MoveQuality get() = judgement.quality

    /** The engine's best move, if it is legal before the judged move. */
    val bestMove: Move? = judgement.bestMove?.takeIf { before.isLegal(it) }

    /** The opponent's best reply, if it is legal after the judged move. */
    val refutation: Move? = judgement.refutation?.takeIf { after.isLegal(it) }

    /** The judged move, written in [language]'s notation. */
    fun san(language: Language): String = before.toSan(judgement.played, language.notation)

    fun bestSan(language: Language): String? = bestMove?.let { before.toSan(it, language.notation) }

    fun refutationSan(language: Language): String? = refutation?.let { after.toSan(it, language.notation) }

    /** The coach's explanation, in [language]. */
    fun explanation(language: Language): List<TextPart> = CoachText.explain(before, after, judgement, language)
}

/** Hint: first the piece to move, then the move. */
data class Hint(val from: Int, val move: Move?)

/** What is kept of a judged move: enough for the move list and the accuracy. */
data class JudgedMove(val quality: MoveQuality, val accuracy: Double)

/** Summary of a finished game. */
data class GameSummary(
    val result: GameResult,
    /** 1 win, 0.5 draw, 0 loss. */
    val playerScore: Double,
    /** Accuracy (0 to 100), null if no move was judged. */
    val accuracy: Double?,
    val counts: Map<MoveQuality, Int>,
    /** Rated game: no help taken (retried move, undo, hint). */
    val rated: Boolean,
    val aids: Int,
    val opponentElo: Int,
) {
    fun count(quality: MoveQuality): Int = counts[quality] ?: 0
    val errors: Int get() = count(MoveQuality.MISTAKE) + count(MoveQuality.BLUNDER)
}

/** A mistake to review: the position before the faulty move and the move that should have been found. */
data class ReviewItem(
    val fen: String,
    val played: Move,
    val best: Move,
    val quality: MoveQuality,
)

data class SessionState(
    val config: GameConfig,
    val position: Position,
    val moves: List<PlayedMove>,
    /** Quality of each of the player's moves, by index in [moves]. */
    val judged: Map<Int, JudgedMove>,
    val phase: Phase,
    val feedback: Feedback?,
    /** Evaluation of the position, from the player's point of view. */
    val evaluation: Score?,
    val hint: Hint?,
    val aids: Int,
    val coachEnabled: Boolean,
    val result: GameResult?,
    val summary: GameSummary?,
    /** Why the engine failed, in every language (phase [Phase.ENGINE_ERROR]). */
    val error: LocalizedText?,
) {
    val lastMove: Move? get() = moves.lastOrNull()?.move
    val isPlayerTurn: Boolean get() = phase == Phase.PLAYER_TURN

    /** Undo: take back the player's last move (and the opponent's reply). */
    val canUndo: Boolean
        get() = when (phase) {
            Phase.FEEDBACK -> true
            Phase.PLAYER_TURN -> moves.size >= 2 && moves.last().side != config.playerSide &&
                moves[moves.size - 2].side == config.playerSide
            else -> false
        }
}

/** What the app does with game events (saving, reviews, Elo). */
interface SessionListener {
    /** A mistake or a blunder: it becomes a review. */
    fun onReview(item: ReviewItem) {}

    /** The game just changed (move played or taken back): a chance to save it. */
    fun onProgress(snapshot: SessionSnapshot) {}

    /** Game over: called only once. */
    fun onFinished(summary: GameSummary) {}
}

/** Depths and delays; the defaults are meant for a phone. */
data class SessionTiming(
    /** Analysis while the player thinks: it digs deeper until the move is played (30 s at most). */
    val preDepth: Int = 30,
    val preTimeMs: Int = 30_000,
    /** Minimum depth to judge a move. */
    val minDepth: Int = 14,
    /** Analysis of the position after the player's move. */
    val afterDepth: Int = 16,
    val afterTimeMs: Int = 1_500,
    /** Deeper double-check before announcing a mistake or a brilliant move. */
    val verifyDepth: Int = 22,
    val verifyTimeMs: Int = 3_000,
    /** Stockfish never replies faster than this, so its move can be seen arriving. */
    val minReplyMs: Long = 600,
)

/**
 * A game against Stockfish with the coach: it analyses while the player thinks, judges
 * each of their moves, stops on mistakes to let them retry, and plays the adaptive
 * opponent.
 *
 * All methods are called from the [scope] thread (the main thread in the app).
 */
class GameSession(
    private val engineFactory: EngineFactory,
    val config: GameConfig,
    private val scope: CoroutineScope,
    private val listener: SessionListener = object : SessionListener {},
    private val random: Random = Random.Default,
    private val timing: SessionTiming = SessionTiming(),
    restore: SessionSnapshot? = null,
) {
    private val startPosition = config.startFen?.let(Position::fromFen) ?: Position.START
    private val game = Game(startPosition)
    private val judged = HashMap<Int, JudgedMove>()
    private val analyses = HashMap<String, SearchResult>()

    private var engine: ChessEngine? = null
    private val engineLock = Mutex()
    private var job: Job? = null
    private var preJob: Deferred<SearchResult?>? = null
    private var preKey: String? = null
    private var preStop: StopSignal? = null

    private var phase = Phase.STARTING
    private var feedback: Feedback? = null
    private var evaluation: Score? = null
    private var hint: Hint? = null
    private var hintKey: String? = null
    private var aids = 0
    private var coachEnabled = config.coachEnabled
    private var summary: GameSummary? = null
    private var error: LocalizedText? = null

    private val _state = MutableStateFlow(snapshotState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        if (restore != null) {
            for (uci in restore.moves) if (!game.playUci(uci)) break
            judged.putAll(restore.judged.filterKeys { it < game.moves.size })
            aids = restore.aids
            coachEnabled = restore.config.coachEnabled
            _state.value = snapshotState()
        }
    }

    /** Starts the engine, then the game. */
    fun start() {
        if (job != null) return
        job = scope.launch { proceed(newGame = true) }
    }

    /** The player's move. Ignored if it is not their turn. */
    fun play(move: Move) {
        if (phase != Phase.PLAYER_TURN || game.sideToMove != config.playerSide) return
        val before = game.position
        val key = keyOf(game.uciMoves())
        val movesBefore = game.uciMoves()
        if (!game.play(move)) return
        hint = null
        feedback = null
        phase = Phase.JUDGING
        publish()
        notifyProgress()
        job = scope.launch {
            guarded { judgeAndContinue(before, movesBefore, key, move) }
        }
    }

    /** After a mistake: let Stockfish reply. */
    fun continueGame() {
        if (phase != Phase.FEEDBACK) return
        feedback = feedback?.copy(pausing = false)
        job = scope.launch { guarded { opponentTurn() } }
    }

    /** After a mistake: take the move back and look for a better one. */
    fun retry() {
        if (phase != Phase.FEEDBACK) return
        takeBack(1)
    }

    /** Take back the player's last move (and Stockfish's reply). */
    fun undo() {
        if (!_state.value.canUndo) return
        if (phase == Phase.FEEDBACK) takeBack(1) else takeBack(2)
    }

    /** Hint: the piece to move, then, on the second press, the move. */
    fun hint() {
        if (phase != Phase.PLAYER_TURN) return
        val key = keyOf(game.uciMoves())
        val moves = game.uciMoves()
        job = scope.launch {
            guarded {
                val analysis = analysisBefore(key, moves) ?: return@guarded
                val best = analysis.bestMove ?: return@guarded
                if (phase != Phase.PLAYER_TURN || keyOf(game.uciMoves()) != key) return@guarded
                if (hintKey != key) {
                    hintKey = key
                    aids++
                    hint = Hint(best.from, null)
                } else {
                    hint = Hint(best.from, best)
                }
                publish()
            }
        }
    }

    fun resign() {
        if (game.isOver || phase == Phase.STARTING) return
        cancelWork()
        game.resign(config.playerSide)
        finish()
    }

    /** Coach on: feedback after each move and pauses on mistakes. */
    fun setCoachEnabled(enabled: Boolean) {
        coachEnabled = enabled
        if (!enabled) {
            feedback = null
            if (phase == Phase.FEEDBACK) {
                phase = Phase.OPPONENT_TURN
                job = scope.launch { guarded { opponentTurn() } }
            }
        }
        publish()
        notifyProgress()
    }

    /** Restarts the engine after a failure. */
    fun retryEngine() {
        if (phase != Phase.ENGINE_ERROR) return
        error = null
        job = scope.launch { proceed(newGame = false) }
    }

    /** What to save to resume the game later. */
    fun snapshot(): SessionSnapshot = SessionSnapshot(
        config = config.copy(coachEnabled = coachEnabled),
        moves = game.uciMoves(),
        aids = aids,
        judged = judged.toMap(),
    )

    fun close() {
        cancelWork()
        job?.cancel()
        engine?.close()
        engine = null
    }

    // --- Game flow ---

    private suspend fun proceed(newGame: Boolean) {
        guarded {
            phase = Phase.STARTING
            publish()
            val e = ensureEngine()
            if (newGame) e.newGame()
            when {
                game.isOver -> finish()
                game.sideToMove == config.playerSide -> startPlayerTurn()
                else -> opponentTurn()
            }
        }
    }

    private fun startPlayerTurn() {
        phase = Phase.PLAYER_TURN
        hint = null
        val moves = game.uciMoves()
        val key = keyOf(moves)
        analyses[key]?.let { evaluation = it.score }
        publish()
        if (analyses[key] == null && preKey != key) {
            preJob?.cancel()
            val stop = StopSignal()
            preStop = stop
            preKey = key
            preJob = scope.async {
                try {
                    val result = withEngine { it.search(analysisRequest(moves, timing.preDepth, timing.preTimeMs, multiPv = 2), stop) }
                    analyses[key] = result
                    if (keyOf(game.uciMoves()) == key && phase == Phase.PLAYER_TURN) {
                        evaluation = result.score
                        publish()
                    }
                    result
                } catch (e: EngineException) {
                    null
                }
            }
        }
    }

    private suspend fun judgeAndContinue(before: Position, movesBefore: List<String>, key: String, move: Move) {
        var pre = analysisBefore(key, movesBefore)
        val ply = game.moves.size - 1
        val after = game.position
        val result = game.result
        val judgement = if (result != null) {
            MoveJudge.judgeFinal(move, pre?.score ?: Score.Centipawns(0), pre?.bestMove, result.scoreFor(config.playerSide))
        } else {
            val moves = game.uciMoves()
            val analysis = withEngine { it.search(analysisRequest(moves, timing.afterDepth, timing.afterTimeMs)) }
            analyses[keyOf(moves)] = analysis
            val first = verdict(before, move, pre, analysis)
            if (first.quality.isError || first.quality == MoveQuality.BRILLIANT) {
                // The coach does not cry mistake (or genius) on a quick analysis:
                // it recounts deeper before speaking.
                if (pre == null || pre.depth < timing.verifyDepth) {
                    pre = withEngine { it.search(analysisRequest(movesBefore, timing.verifyDepth, timing.verifyTimeMs, multiPv = 2)) }
                    analyses[key] = pre
                }
                val deep = withEngine { it.search(analysisRequest(moves, timing.verifyDepth, timing.verifyTimeMs)) }
                analyses[keyOf(moves)] = deep
                verdict(before, move, pre, deep)
            } else {
                first
            }
        }
        val scoreBefore = pre?.score ?: Score.Centipawns(0)
        judged[ply] = JudgedMove(judgement.quality, judgement.accuracy)
        evaluation = judgement.scoreAfter
        val best = pre?.bestMove
        if (best != null && best != move &&
            (judgement.quality == MoveQuality.MISTAKE || judgement.quality == MoveQuality.BLUNDER)
        ) {
            listener.onReview(ReviewItem(before.toFen(), move, best, judgement.quality))
        }
        val pause = coachEnabled && judgement.quality.isError && result == null
        feedback = if (coachEnabled) {
            Feedback(
                ply = ply,
                judgement = judgement,
                before = before,
                after = after,
                scoreBefore = scoreBefore,
                pausing = pause,
            )
        } else {
            null
        }
        notifyProgress()
        when {
            result != null -> finish()
            pause -> {
                phase = Phase.FEEDBACK
                publish()
            }
            else -> {
                publish()
                opponentTurn()
            }
        }
    }

    private suspend fun opponentTurn() {
        phase = Phase.OPPONENT_TURN
        hint = null
        publish()
        val started = System.nanoTime()
        val settings = EngineSettings.forElo(config.opponentElo)
        val moves = game.uciMoves()
        val result = withEngine {
            it.search(SearchRequest(config.startFen, moves, settings.limits(), settings.options()))
        }
        val position = game.position
        val picked = if (settings.limitStrength) {
            result.bestMove
        } else {
            val candidates = result.lines.mapNotNull { line -> line.firstMove?.let { Candidate(it, line.score) } }
            AdaptiveOpponent.pick(candidates, settings, random) ?: result.bestMove
        }
        val move = picked?.takeIf { position.isLegal(it) } ?: result.bestMove?.takeIf { position.isLegal(it) }
            ?: position.legalMoves.firstOrNull()
            ?: return finish()
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        if (elapsedMs < timing.minReplyMs) delay(timing.minReplyMs - elapsedMs)
        if (keyOf(game.uciMoves()) != keyOf(moves)) return
        game.play(move)
        feedback = feedback?.copy(pausing = false, stale = true)
        notifyProgress()
        if (game.isOver) finish() else startPlayerTurn()
    }

    private fun finish() {
        cancelPreAnalysis()
        val result = game.result ?: return
        phase = Phase.OVER
        hint = null
        feedback = feedback?.copy(pausing = false)
        if (summary == null) {
            val values = judged.values
            summary = GameSummary(
                result = result,
                playerScore = result.scoreFor(config.playerSide),
                accuracy = if (values.isEmpty()) null else Accuracy.ofGame(values.map { it.accuracy }),
                counts = values.groupingBy { it.quality }.eachCount(),
                rated = aids == 0,
                aids = aids,
                opponentElo = config.opponentElo,
            )
            publish()
            listener.onFinished(summary!!)
        } else {
            publish()
        }
    }

    // --- Helpers ---

    /** Analysis of the position before the player's move: the one made while they thought, deepened if needed. */
    private suspend fun analysisBefore(key: String, moves: List<String>): SearchResult? {
        analyses[key]?.let { if (it.depth >= timing.minDepth && it.bestMove != null) return it }
        if (preKey == key) {
            preStop?.request()
            val partial = try {
                preJob?.await()
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive()
                null
            }
            if (partial != null && partial.depth >= timing.minDepth && partial.bestMove != null) return partial
        }
        val deeper = withEngine { it.search(analysisRequest(moves, timing.minDepth + 2, timing.afterTimeMs, multiPv = 2)) }
        analyses[key] = deeper
        return deeper
    }

    /** Judges a move from the analyses before and after it. */
    private fun verdict(before: Position, move: Move, pre: SearchResult?, analysis: SearchResult): MoveJudgement {
        val scoreBefore = pre?.score ?: Score.Centipawns(0)
        val plain = MoveJudge.judge(move, scoreBefore, pre?.bestMove, analysis.score ?: Score.Centipawns(0), analysis.bestMove)
        val brilliant = Brilliance.isBrilliant(
            before = before,
            judgement = plain,
            scoreBefore = scoreBefore,
            reply = analysis.best?.moves.orEmpty(),
            alternatives = pre?.lines.orEmpty().map { it.moves },
        )
        return if (brilliant) plain.copy(quality = MoveQuality.BRILLIANT) else plain
    }

    private fun takeBack(plies: Int) {
        cancelWork()
        repeat(plies) {
            game.undo()
            judged.remove(game.moves.size)
        }
        aids++
        feedback = null
        evaluation = analyses[keyOf(game.uciMoves())]?.score
        notifyProgress()
        startPlayerTurn()
    }

    /**
     * Full-strength analysis. Before the player's move, two lines: the second one tells
     * whether a sacrifice was a choice or a forced loss (brilliant move).
     */
    private fun analysisRequest(moves: List<String>, depth: Int, timeMs: Int, multiPv: Int = 1) = SearchRequest(
        startFen = config.startFen,
        moves = moves,
        limits = SearchLimits(depth = depth, moveTimeMs = timeMs),
        options = EngineSettings.analysis(multiPv = multiPv),
    )

    private suspend fun ensureEngine(): ChessEngine = engineLock.withLock {
        engine ?: engineFactory.start().also { engine = it }
    }

    /** Runs [block] with the engine, restarting it once if it crashed. */
    private suspend fun <T> withEngine(block: suspend (ChessEngine) -> T): T {
        var restarted = false
        while (true) {
            val e = ensureEngine()
            try {
                return block(e)
            } catch (ex: EngineException) {
                if (restarted) throw ex
                restarted = true
                e.close()
                if (engine === e) engine = null
            }
        }
    }

    /** An engine failure stops the game cleanly, with a message. */
    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: EngineException) {
            cancelPreAnalysis()
            phase = Phase.ENGINE_ERROR
            error = e.text
            publish()
        }
    }

    private fun cancelPreAnalysis() {
        preStop?.request()
        preJob?.cancel()
        preJob = null
        preKey = null
        preStop = null
    }

    private fun cancelWork() {
        cancelPreAnalysis()
        job?.cancel()
    }

    private fun keyOf(moves: List<String>): String = moves.joinToString(" ")

    private fun notifyProgress() {
        if (!game.isOver) listener.onProgress(snapshot())
    }

    private fun publish() {
        _state.value = snapshotState()
    }

    private fun snapshotState() = SessionState(
        config = config,
        position = game.position,
        moves = game.moves.toList(),
        judged = judged.toMap(),
        phase = phase,
        feedback = feedback,
        evaluation = evaluation,
        hint = hint,
        aids = aids,
        coachEnabled = coachEnabled,
        result = game.result,
        summary = summary,
        error = error,
    )
}
