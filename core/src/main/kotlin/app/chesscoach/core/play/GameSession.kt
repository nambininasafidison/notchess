package app.chesscoach.core.play

import app.chesscoach.core.Game
import app.chesscoach.core.GameResult
import app.chesscoach.core.Move
import app.chesscoach.core.Notation
import app.chesscoach.core.PlayedMove
import app.chesscoach.core.Position
import app.chesscoach.core.Side
import app.chesscoach.core.coach.Accuracy
import app.chesscoach.core.coach.Brilliance
import app.chesscoach.core.coach.AdaptiveOpponent
import app.chesscoach.core.coach.Candidate
import app.chesscoach.core.coach.CoachText
import app.chesscoach.core.coach.EngineSettings
import app.chesscoach.core.coach.MoveJudge
import app.chesscoach.core.coach.MoveJudgement
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.coach.Score
import app.chesscoach.core.coach.TextPart
import app.chesscoach.core.engine.ChessEngine
import app.chesscoach.core.engine.EngineException
import app.chesscoach.core.engine.EngineFactory
import app.chesscoach.core.engine.SearchLimits
import app.chesscoach.core.engine.SearchRequest
import app.chesscoach.core.engine.SearchResult
import app.chesscoach.core.engine.StopSignal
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

/** Réglages d'une partie contre le moteur. */
data class GameConfig(
    val playerSide: Side,
    val opponentElo: Int,
    val coachEnabled: Boolean = true,
    /** Position de départ, null pour la position initiale. */
    val startFen: String? = null,
)

/** Ce qui se passe en ce moment dans la partie. */
enum class Phase {
    /** Le moteur démarre. */
    STARTING,

    /** À toi de jouer. */
    PLAYER_TURN,

    /** Le coach analyse ton coup. */
    JUDGING,

    /** Le coach s'arrête sur une erreur : rejouer ou continuer. */
    FEEDBACK,

    /** Stockfish réfléchit. */
    OPPONENT_TURN,

    /** Partie terminée. */
    OVER,

    /** Le moteur n'a pas pu démarrer ou s'est arrêté. */
    ENGINE_ERROR,
}

/** Le retour du coach sur ton dernier coup. */
data class Feedback(
    /** Indice du coup jugé dans la liste des coups. */
    val ply: Int,
    val judgement: MoveJudgement,
    val san: String,
    val bestSan: String?,
    val refutationSan: String?,
    /** Évaluation avant le coup, de ton point de vue. */
    val scoreBefore: Score,
    val explanation: List<TextPart>,
    /** Vrai tant que le coach attend « Rejouer le coup » ou « Continuer ». */
    val pausing: Boolean,
    /** Vrai une fois que l'adversaire a répondu : les flèches ne s'appliquent plus. */
    val stale: Boolean = false,
) {
    val quality: MoveQuality get() = judgement.quality
}

/** Indice : d'abord la pièce à jouer, puis le coup. */
data class Hint(val from: Int, val move: Move?)

/** Ce que l'on retient d'un coup jugé : assez pour la liste des coups et la précision. */
data class JudgedMove(val quality: MoveQuality, val accuracy: Double)

/** Bilan d'une partie terminée. */
data class GameSummary(
    val result: GameResult,
    /** 1 victoire, 0,5 nulle, 0 défaite. */
    val playerScore: Double,
    /** Précision (0 à 100), null si aucun coup n'a été jugé. */
    val accuracy: Double?,
    val counts: Map<MoveQuality, Int>,
    /** Partie classée : aucune aide (coup rejoué, annulé, indice). */
    val rated: Boolean,
    val aids: Int,
    val opponentElo: Int,
) {
    fun count(quality: MoveQuality): Int = counts[quality] ?: 0
    val errors: Int get() = count(MoveQuality.MISTAKE) + count(MoveQuality.BLUNDER)
}

/** Une erreur à réviser : la position avant le coup fautif et le coup qu'il fallait trouver. */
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
    /** Qualité de chacun de tes coups, par indice dans [moves]. */
    val judged: Map<Int, JudgedMove>,
    val phase: Phase,
    val feedback: Feedback?,
    /** Évaluation de la position, de ton point de vue. */
    val evaluation: Score?,
    val hint: Hint?,
    val aids: Int,
    val coachEnabled: Boolean,
    val result: GameResult?,
    val summary: GameSummary?,
    val error: String?,
) {
    val lastMove: Move? get() = moves.lastOrNull()?.move
    val isPlayerTurn: Boolean get() = phase == Phase.PLAYER_TURN

    /** « Annuler » : reprendre ton dernier coup (et la réponse de l'adversaire). */
    val canUndo: Boolean
        get() = when (phase) {
            Phase.FEEDBACK -> true
            Phase.PLAYER_TURN -> moves.size >= 2 && moves.last().side != config.playerSide &&
                moves[moves.size - 2].side == config.playerSide
            else -> false
        }
}

/** Ce que l'app fait des événements de la partie (sauvegarde, révisions, Elo). */
interface SessionListener {
    /** Une erreur ou une gaffe : elle devient une révision. */
    fun onReview(item: ReviewItem) {}

    /** La partie vient de changer (coup joué ou repris) : l'occasion de la sauvegarder. */
    fun onProgress(snapshot: SessionSnapshot) {}

    /** Partie terminée : appelé une seule fois. */
    fun onFinished(summary: GameSummary) {}
}

/** Profondeurs et délais ; les valeurs par défaut sont pensées pour un téléphone. */
data class SessionTiming(
    /** Analyse pendant que tu réfléchis : elle creuse jusqu'à ton coup (30 s au plus). */
    val preDepth: Int = 30,
    val preTimeMs: Int = 30_000,
    /** Profondeur minimale pour juger un coup. */
    val minDepth: Int = 14,
    /** Analyse de la position après ton coup. */
    val afterDepth: Int = 16,
    val afterTimeMs: Int = 1_500,
    /** Contre-vérification, plus profonde, avant d'annoncer une erreur ou un coup brillant. */
    val verifyDepth: Int = 22,
    val verifyTimeMs: Int = 3_000,
    /** Stockfish ne répond jamais plus vite, pour qu'on voie son coup arriver. */
    val minReplyMs: Long = 600,
)

/**
 * Une partie contre Stockfish avec le coach : il analyse pendant que tu réfléchis, juge
 * chacun de tes coups, s'arrête sur les erreurs pour te laisser rejouer, et fait jouer
 * l'adversaire adaptatif.
 *
 * Toutes les méthodes s'appellent depuis le fil de [scope] (le fil principal dans l'app).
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
    private var error: String? = null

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

    /** Démarre le moteur puis la partie. */
    fun start() {
        if (job != null) return
        job = scope.launch { proceed(newGame = true) }
    }

    /** Ton coup. Ignoré si ce n'est pas à toi. */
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

    /** Après une erreur : laisser Stockfish répondre. */
    fun continueGame() {
        if (phase != Phase.FEEDBACK) return
        feedback = feedback?.copy(pausing = false)
        job = scope.launch { guarded { opponentTurn() } }
    }

    /** Après une erreur : reprendre le coup et en chercher un meilleur. */
    fun retry() {
        if (phase != Phase.FEEDBACK) return
        takeBack(1)
    }

    /** Reprendre ton dernier coup (et la réponse de Stockfish). */
    fun undo() {
        if (!_state.value.canUndo) return
        if (phase == Phase.FEEDBACK) takeBack(1) else takeBack(2)
    }

    /** Indice : la pièce à jouer, puis, au deuxième appui, le coup. */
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

    /** Coach actif : retours après chaque coup et pauses sur les erreurs. */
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

    /** Relance le moteur après une panne. */
    fun retryEngine() {
        if (phase != Phase.ENGINE_ERROR) return
        error = null
        job = scope.launch { proceed(newGame = false) }
    }

    /** Ce qu'il faut sauvegarder pour reprendre la partie plus tard. */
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

    // --- Déroulement ---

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
                // Le coach ne crie pas à l'erreur (ni au génie) sur une analyse rapide :
                // il recompte plus profond avant de parler.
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
                san = before.toSan(move, Notation.FRENCH),
                bestSan = best?.takeIf { before.isLegal(it) }?.let { before.toSan(it, Notation.FRENCH) },
                refutationSan = judgement.refutation?.takeIf { after.isLegal(it) }?.let { after.toSan(it, Notation.FRENCH) },
                scoreBefore = scoreBefore,
                explanation = CoachText.explain(before, after, judgement),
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

    // --- Outils ---

    /** L'analyse de la position avant ton coup : celle faite pendant ta réflexion, approfondie si besoin. */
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

    /** Jugement d'un coup à partir des analyses avant et après lui. */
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
     * Analyse à pleine force. Avant ton coup, deux variantes : la deuxième dit si un
     * sacrifice était un choix ou une perte forcée (coup brillant).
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

    /** Exécute [block] avec le moteur, en le relançant une fois s'il est tombé. */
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

    /** Une panne de moteur arrête la partie proprement, avec un message. */
    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: EngineException) {
            cancelPreAnalysis()
            phase = Phase.ENGINE_ERROR
            error = e.message ?: "Le moteur s'est arrêté."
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
