package app.notchess.core.play

import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.AdaptiveOpponent
import app.notchess.core.coach.Candidate
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.MoveQuality
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.StopSignal
import app.notchess.core.online.TimeControl
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Settings of a game against the engine. */
data class GameConfig(
    val playerSide: Side,
    val opponentElo: Int,
    /** Starting position, null for the standard initial position. */
    val startFen: String? = null,
    /** The clock, null for a game without one. */
    val timeControl: TimeControl? = null,
)

/** What is happening in the game right now. */
enum class Phase {
    /** The engine is starting. */
    STARTING,

    /** The player's turn. */
    PLAYER_TURN,

    /** Stockfish is thinking. */
    OPPONENT_TURN,

    /** Game over. */
    OVER,

    /** The engine could not start or has stopped. */
    ENGINE_ERROR,
}

/** Hint: first the piece to move, then the move. */
data class Hint(val from: Int, val move: Move?)

/**
 * Summary of a finished game, known as soon as it ends. How well the player played
 * comes later, from the analysis of the whole game.
 */
data class GameSummary(
    val result: GameResult,
    /** 1 win, 0.5 draw, 0 loss. */
    val playerScore: Double,
    /** Rated game: the player made a move, and took no help (undo, hint). */
    val rated: Boolean,
    val aids: Int,
    val opponentElo: Int,
)

/**
 * A mistake to review: the position before the faulty move and the move that should have
 * been found, with what leads to it and what follows, when the analysis knows them.
 */
data class ReviewItem(
    val fen: String,
    val played: Move,
    val best: Move,
    val quality: MoveQuality,
    /** The moves of the game just before the position ([MistakeContext.lead]), from [MistakeContext.leadFen]. */
    val context: MistakeContext = MistakeContext.NONE,
)

/**
 * What is known around a mistake: the moves that led to it, the engine's best line from
 * the position (starting with the best move) and its punishment (the opponent's best line
 * after the move played), and the game it comes from.
 */
data class MistakeContext(
    /** Position before [lead]; null without a lead. */
    val leadFen: String? = null,
    val lead: List<Move> = emptyList(),
    val bestLine: List<Move> = emptyList(),
    val refutation: List<Move> = emptyList(),
    /** The game's id as the analyser knows it ("notchess:…", "lichess:…"), and the move's index in it. */
    val gameId: String? = null,
    val ply: Int? = null,
) {
    companion object {
        val NONE = MistakeContext()

        /** Moves shown before the question: the last two of each side. */
        const val LEAD_PLIES = 4

        /** Longest line kept, best line or punishment. */
        const val LINE_PLIES = 8

        /** The first moves of [moves] that can be played one after the other from [start], at most [max]. */
        fun legalLine(start: Position, moves: List<Move>, max: Int = LINE_PLIES): List<Move> {
            val line = ArrayList<Move>()
            var position = start
            for (move in moves) {
                if (line.size >= max || !position.isLegal(move)) break
                line += move
                position = position.play(move)
            }
            return line
        }
    }
}

data class SessionState(
    val config: GameConfig,
    val position: Position,
    val moves: List<PlayedMove>,
    val phase: Phase,
    val hint: Hint?,
    /** The coach is looking for the hint. */
    val hintPending: Boolean,
    val aids: Int,
    val result: GameResult?,
    val summary: GameSummary?,
    /** Why the engine failed, in every language (phase [Phase.ENGINE_ERROR]). */
    val error: LocalizedText?,
    /** Both players' time, for a game with a clock. */
    val clock: ClockState? = null,
) {
    val lastMove: Move? get() = moves.lastOrNull()?.move
    val isPlayerTurn: Boolean get() = phase == Phase.PLAYER_TURN

    /**
     * Undo: while Stockfish thinks, take back the player's move; on the player's turn,
     * their last move and Stockfish's reply.
     */
    val canUndo: Boolean
        get() = when (phase) {
            Phase.OPPONENT_TURN -> moves.isNotEmpty() && moves.last().side == config.playerSide
            Phase.PLAYER_TURN -> moves.size >= 2 && moves.last().side != config.playerSide &&
                moves[moves.size - 2].side == config.playerSide
            else -> false
        }

    /** The player has not made a move yet: leaving now calls the game off instead of losing it. */
    val canAbort: Boolean
        get() = (phase == Phase.PLAYER_TURN || phase == Phase.OPPONENT_TURN) && moves.none { it.side == config.playerSide }
}

/** What the app does with game events (saving, Elo). */
interface SessionListener {
    /** The game just changed (move played or taken back): a chance to save it. */
    fun onProgress(snapshot: SessionSnapshot) {}

    /** Game over: called only once. */
    fun onFinished(summary: GameSummary) {}
}

/** Depths and delays; the defaults are meant for a phone. */
data class SessionTiming(
    /** The search behind a hint. */
    val hintDepth: Int = 18,
    val hintTimeMs: Int = 1_500,
    /** Stockfish never replies faster than this, so its move can be seen arriving. */
    val minReplyMs: Long = 600,
    /** The time source of the clock, in milliseconds. */
    val now: () -> Long = MonotonicTime::now,
)

/** Milliseconds that only go forward, the time base of the clocks (screens use it too). */
object MonotonicTime {
    fun now(): Long = System.nanoTime() / 1_000_000
}

/**
 * A game against the adaptive Stockfish. Only Stockfish thinks during the game: the
 * player's moves are not analysed one by one, the whole game is analysed once it is
 * over (see [app.notchess.core.online.GameAnalyzer]). The engine only works for the
 * player when they ask for a hint.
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

    private var engine: ChessEngine? = null
    private val engineLock = Mutex()
    private var job: Job? = null
    private var clockJob: Job? = null
    private val clock: ChessClock? = config.timeControl?.let { control ->
        val saved = restore?.clock?.takeIf { it.control == control }
        ChessClock(control, saved?.whiteMs ?: control.initialMs, saved?.blackMs ?: control.initialMs)
    }
    private var hintJob: Job? = null
    private var hintStop: StopSignal? = null

    /** Best moves found for hints, by position (moves played so far). */
    private val hintMoves = HashMap<String, Move>()

    private var phase = Phase.STARTING
    private var hint: Hint? = null
    private var hintKey: String? = null
    private var aids = 0
    private var summary: GameSummary? = null
    private var error: LocalizedText? = null

    private val _state = MutableStateFlow(snapshotState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        if (restore != null) {
            for (uci in restore.moves) if (!game.playUci(uci)) break
            aids = restore.aids
            _state.value = snapshotState()
        }
    }

    /** Starts the engine, then the game. */
    fun start() {
        if (job != null) return
        job = scope.launch { proceed(newGame = true) }
    }

    /** The player's move. Ignored if it is not their turn. Stockfish replies straight away. */
    fun play(move: Move) {
        if (phase != Phase.PLAYER_TURN || game.sideToMove != config.playerSide) return
        if (!game.play(move)) return
        clock?.press(config.playerSide, timing.now())
        cancelHint()
        hint = null
        notifyProgress()
        if (game.isOver) {
            finish()
            return
        }
        phase = Phase.OPPONENT_TURN
        publish()
        job = scope.launch { guarded { opponentTurn() } }
    }

    /** Take back the player's last move (and Stockfish's reply if it came). */
    fun undo() {
        if (!_state.value.canUndo) return
        takeBack(if (phase == Phase.OPPONENT_TURN) 1 else 2)
    }

    /** Hint: the piece to move, then, on the second press, the move. */
    fun hint() {
        if (phase != Phase.PLAYER_TURN || hintJob?.isActive == true) return
        val moves = game.uciMoves()
        val key = keyOf(moves)
        hintJob = scope.launch {
            guarded {
                val best = hintMoves[key] ?: run {
                    val stop = StopSignal()
                    hintStop = stop
                    publish()
                    val request = SearchRequest(
                        startFen = config.startFen,
                        moves = moves,
                        limits = SearchLimits(depth = timing.hintDepth, moveTimeMs = timing.hintTimeMs),
                        options = EngineSettings.analysis(),
                    )
                    val found = withEngine { it.search(request, stop) }.bestMove
                    hintStop = null
                    found?.takeIf { !stop.isRequested }?.also { hintMoves[key] = it }
                }
                if (best == null || phase != Phase.PLAYER_TURN || keyOf(game.uciMoves()) != key || !game.position.isLegal(best)) {
                    publish()
                    return@guarded
                }
                if (hintKey != key) {
                    hintKey = key
                    aids++
                    hint = Hint(best.from, null)
                } else {
                    hint = Hint(best.from, best)
                }
                publish()
                notifyProgress()
            }
        }
    }

    fun resign() {
        if (game.isOver || phase == Phase.STARTING) return
        cancelWork()
        game.resign(config.playerSide)
        finish()
    }

    /** Calls off a game the player has not started: no result, nothing to rate. True if it did. */
    fun abort(): Boolean {
        if (!_state.value.canAbort) return false
        close()
        phase = Phase.OVER
        publish()
        return true
    }

    /** Restarts the engine after a failure. */
    fun retryEngine() {
        if (phase != Phase.ENGINE_ERROR) return
        error = null
        job = scope.launch { proceed(newGame = false) }
    }

    /** What to save to resume the game later. */
    fun snapshot(): SessionSnapshot = SessionSnapshot(
        config = config,
        moves = game.uciMoves(),
        aids = aids,
        clock = clock?.state(timing.now()),
    )

    fun close() {
        cancelWork()
        clockJob?.cancel()
        closeEngine()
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
        runClock(config.playerSide)
        publish()
    }

    /** The clock of [side], whose turn it is, runs (once the game has started) and is watched. */
    private fun runClock(side: Side) {
        val c = clock ?: return
        if (game.moves.isEmpty()) return
        if (c.running != side) c.start(side, timing.now())
        if (clockJob?.isActive == true) return
        clockJob = scope.launch {
            while (true) {
                val running = c.running ?: return@launch
                val left = c.remaining(running, timing.now())
                if (left <= 0) {
                    flag(running)
                    return@launch
                }
                delay(left.coerceIn(20, 250))
            }
        }
    }

    /** [side]'s time ran out: it loses, or draws if the other side cannot mate. */
    private fun flag(side: Side) {
        if (game.isOver) return
        cancelWork()
        game.timeout(side)
        finish()
    }

    private suspend fun opponentTurn() {
        phase = Phase.OPPONENT_TURN
        hint = null
        publish()
        val engineSide = config.playerSide.opposite
        runClock(engineSide)
        val started = System.nanoTime()
        val settings = EngineSettings.forElo(config.opponentElo)
        val moves = game.uciMoves()
        // With a clock, Stockfish spends its own time, as a player would.
        val left = clock?.remaining(engineSide, timing.now())
        val limits = if (clock != null && left != null) {
            val budget = ChessClock.engineBudget(left, clock.control)
            settings.limits().let { it.copy(moveTimeMs = minOf(it.moveTimeMs ?: Int.MAX_VALUE, budget.toInt())) }
        } else {
            settings.limits()
        }
        val result = withEngine {
            it.search(SearchRequest(config.startFen, moves, limits, settings.options()))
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
        val minReply = if (left != null) minOf(timing.minReplyMs, left / 100) else timing.minReplyMs
        if (elapsedMs < minReply) delay(minReply - elapsedMs)
        if (keyOf(game.uciMoves()) != keyOf(moves) || game.isOver) return
        game.play(move)
        clock?.press(engineSide, timing.now())
        notifyProgress()
        if (game.isOver) finish() else startPlayerTurn()
    }

    private fun finish() {
        cancelHint()
        val result = game.result ?: return
        clock?.stop(timing.now())
        clockJob?.cancel()
        phase = Phase.OVER
        hint = null
        if (summary == null) {
            summary = GameSummary(
                result = result,
                playerScore = result.scoreFor(config.playerSide),
                rated = aids == 0 && game.moves.any { it.side == config.playerSide },
                aids = aids,
                opponentElo = config.opponentElo,
            )
            publish()
            // The game is over: Stockfish's memory goes back to the phone (the analysis starts its own).
            closeEngine()
            listener.onFinished(summary!!)
        } else {
            publish()
        }
    }

    // --- Helpers ---

    private fun takeBack(plies: Int) {
        cancelWork()
        repeat(plies) { game.undo() }
        aids++
        if (game.moves.isEmpty()) clock?.stop(timing.now())
        notifyProgress()
        startPlayerTurn()
    }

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
            cancelHint()
            phase = Phase.ENGINE_ERROR
            error = e.text
            publish()
        }
    }

    private fun cancelHint() {
        hintStop?.request()
        hintStop = null
        hintJob?.cancel()
        hintJob = null
    }

    private fun cancelWork() {
        cancelHint()
        job?.cancel()
    }

    private fun closeEngine() {
        engine?.close()
        engine = null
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
        phase = phase,
        hint = hint,
        hintPending = hintStop != null,
        aids = aids,
        result = game.result,
        summary = summary,
        error = error,
        clock = clock?.state(timing.now()),
    )
}
