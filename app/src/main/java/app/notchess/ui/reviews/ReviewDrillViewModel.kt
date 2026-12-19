package app.notchess.ui.reviews

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.play.MistakeContext
import app.notchess.core.review.GameMistakes
import app.notchess.core.review.GameRecord
import app.notchess.core.review.PositionExplorer
import app.notchess.core.review.ReviewDrill
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.StoredReview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the player is in the review drill. */
enum class DrillStage {
    /** No drill: the list of reviews. */
    IDLE,

    /** The moves of the game that led to the mistake are played again. */
    CONTEXT,

    /** The player looks for the move (again after a wrong try, while tries are left). */
    ASKING,

    /** Stockfish checks whether the move tried is as good as the best one. */
    CHECKING,

    /** Found: the move is shown. */
    RIGHT,

    /** Missed (no try left, or the solution asked for): the best move is shown with an arrow. */
    WRONG,

    /** Every position of the drill was answered. */
    DONE,
}

/** Which mistakes the drill goes through. */
enum class DrillMode {
    /** The positions due today (spaced repetition). */
    DUE,

    /** Mistakes chosen in the list, due or not. */
    PRACTICE,

    /** The mistakes of one game, from its report. */
    GAME,
}

/** What a line shown on the board explains. */
enum class LineKind {
    /** Why the move played in the game was a mistake: the opponent's answer. */
    WHY,

    /** Why the move just tried does not work. */
    WHY_TRY,

    /** The best move and what follows. */
    BEST,
}

/** A line played on the board from [start], [shown] of its moves played so far. */
data class ShownLine(val kind: LineKind, val start: Position, val moves: List<Move>, val shown: Int) {
    val position: Position get() = moves.take(shown).fold(start) { p, m -> p.play(m) }
    val lastMove: Move? get() = moves.getOrNull(shown - 1)
}

/** One question of the drill; [stored]: a review of the profile, whose schedule the answer moves. */
data class DrillCard(val review: StoredReview, val stored: Boolean)

/**
 * "Retry my mistakes": each mistake is replayed from the moves that led to it, and the
 * player has [ReviewDrill.MAX_TRIES] tries and a hint to find a better move; any move as
 * good as the engine's counts. Then "why" plays the punishment of the move played, and the
 * best line plays what should have happened. A position found at the first try, without
 * hint, moves up the schedule; otherwise it goes back to the first box and comes back once
 * more at the end of the drill.
 */
class ReviewDrillViewModel(
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    engines: EngineFactory? = null,
) : ViewModel() {
    private val explorer: PositionExplorer? = engines?.let { PositionExplorer(it, depth = 16, timeMs = 500) }

    var stage by mutableStateOf(DrillStage.IDLE)
        private set
    var mode by mutableStateOf(DrillMode.DUE)
        private set

    /** The position being asked. */
    var current by mutableStateOf<StoredReview?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set

    /** While the game's moves are played again: the board and the last move. */
    var contextPosition by mutableStateOf<Position?>(null)
        private set
    var contextMove by mutableStateOf<Move?>(null)
        private set

    /** The player's answer: the move found, or the last wrong one; null if the solution was asked for. */
    var answer by mutableStateOf<Move?>(null)
        private set

    /** The move found is not the engine's but as good. */
    var alternative by mutableStateOf(false)
        private set

    /** Wrong tries on this position, and the line that refutes the last one when the engine found it. */
    var tries by mutableStateOf(0)
        private set
    var lastTry by mutableStateOf<Move?>(null)
        private set
    private var tryLine: List<Move> = emptyList()

    /** The piece to move was shown. */
    var hinted by mutableStateOf(false)
        private set

    /** A line played on the board ("why", "best line"); null when the question is shown. */
    var line by mutableStateOf<ShownLine?>(null)
        private set

    /** Stockfish is looking for a line to show. */
    var lineLoading by mutableStateOf(false)
        private set

    /** Number of the current question (from 1) and number of questions, repeats included. */
    var number by mutableStateOf(0)
        private set
    var total by mutableStateOf(0)
        private set

    /** Positions of the drill (each counted once) and those found at the first try. */
    var positions by mutableStateOf(0)
        private set
    var firstTry by mutableStateOf(0)
        private set

    /** Positions learned during this drill. */
    var learned by mutableStateOf(0)
        private set

    private val queue = ArrayList<DrillCard>()
    private val missed = HashSet<String>()
    private var recorded = false
    private var index = 0
    private var job: Job? = null
    private var lineJob: Job? = null

    val triesLeft: Int get() = (ReviewDrill.MAX_TRIES - tries).coerceAtLeast(0)

    /** Starts a drill over the positions due now; does nothing if none is due. */
    fun start() {
        val due = profiles.profile.dueReviews(profiles.now())
        begin(DrillMode.DUE, due.map { DrillCard(it, stored = true) })
    }

    /** Replays [reviews] (from the list), due or not. */
    fun practise(reviews: List<StoredReview>) {
        begin(DrillMode.PRACTICE, reviews.map { DrillCard(it, stored = true) })
    }

    /**
     * Replays the mistakes of [record], in the order of the game. Those kept in the reviews
     * move their schedule; the others (the free board, a game whose reviews are gone) are
     * just replayed.
     */
    fun replayGame(record: GameRecord) {
        val now = profiles.now()
        val reviews = profiles.profile.reviews.associateBy { it.key }
        val cards = GameMistakes.of(record).map { item ->
            val stored = reviews[ReviewDrill.positionKey(item.fen)]
            if (stored != null) {
                // The game's moves before it are always known here; the stored lines may be longer.
                val context = stored.context
                DrillCard(
                    stored.copy(
                        context = item.context.copy(
                            bestLine = context.bestLine.takeIf { it.size > item.context.bestLine.size } ?: item.context.bestLine,
                            refutation = context.refutation.takeIf { it.size > item.context.refutation.size } ?: item.context.refutation,
                        ),
                    ),
                    stored = true,
                )
            } else {
                DrillCard(StoredReview(item.fen, item.played, item.best, item.quality, now, context = item.context), stored = false)
            }
        }
        begin(DrillMode.GAME, cards)
    }

    private fun begin(mode: DrillMode, cards: List<DrillCard>) {
        if (cards.isEmpty()) return
        job?.cancel()
        lineJob?.cancel()
        this.mode = mode
        queue.clear()
        queue += cards
        missed.clear()
        index = 0
        positions = cards.size
        firstTry = 0
        learned = 0
        ask()
    }

    /** Skips the replay of the game's moves. */
    fun skipContext() {
        if (stage != DrillStage.CONTEXT) return
        job?.cancel()
        endContext()
    }

    fun play(move: Move) {
        val review = current ?: return
        if (stage != DrillStage.ASKING) return
        if (ReviewDrill.isRight(position, review.best, move)) {
            found(move, alternative = false)
            return
        }
        val engine = explorer
        if (engine == null) {
            wrongTry(move, emptyList())
            return
        }
        // Another move may be just as good: Stockfish compares it with the best one.
        stage = DrillStage.CHECKING
        answer = move
        val asked = position
        job = viewModelScope.launch {
            val verdict = try {
                val before = engine.evaluate(asked)
                val after = engine.evaluate(asked.play(move))
                val mover = asked.sideToMove
                fun moverView(score: app.notchess.core.coach.Score?) = score?.let { if (mover == Side.WHITE) it else it.negate() }
                val best = moverView(before.score)
                val tried = moverView(after.score)
                val asGood = best != null && tried != null && ReviewDrill.isAsGood(best, tried)
                asGood to after.line
            } catch (e: CancellationException) {
                throw e
            } catch (e: EngineException) {
                false to emptyList()
            }
            if (stage != DrillStage.CHECKING) return@launch
            if (verdict.first) found(move, alternative = true) else wrongTry(move, verdict.second)
        }
    }

    /** Shows the square of the piece to move; the position then counts as missed for the schedule. */
    fun hint() {
        val review = current ?: return
        if (stage != DrillStage.ASKING || hinted) return
        hinted = true
        record(review, false)
    }

    /** The player gives up on this position: the answer is shown. */
    fun reveal() {
        val review = current ?: return
        if (stage != DrillStage.ASKING) return
        answer = null
        record(review, false)
        sounds.play(Sound.WRONG)
        stage = DrillStage.WRONG
    }

    /** Plays on the board why the game's move was a mistake: the opponent's answer and what follows. */
    fun showWhy() {
        val review = current ?: return
        job?.cancel()
        val played = review.played?.takeIf { position.isLegal(it) } ?: return
        showLine(LineKind.WHY, position.play(played), review.context.refutation, shownFirst = 0)
    }

    /** Plays on the board why the last move tried does not work. */
    fun showWhyTry() {
        val tried = lastTry?.takeIf { position.isLegal(it) } ?: return
        showLine(LineKind.WHY_TRY, position.play(tried), tryLine, shownFirst = 0)
    }

    /** Plays on the board the best move and what follows. */
    fun showBest() {
        val review = current ?: return
        job?.cancel()
        val known = review.context.bestLine.takeIf { it.firstOrNull() == review.best } ?: listOf(review.best)
        showLine(LineKind.BEST, position, known, shownFirst = 0, minimum = 2)
    }

    private fun showLine(kind: LineKind, start: Position, known: List<Move>, shownFirst: Int, minimum: Int = 1) {
        if (stage != DrillStage.RIGHT && stage != DrillStage.WRONG && stage != DrillStage.ASKING) return
        lineJob?.cancel()
        val engine = explorer
        line = ShownLine(kind, start, MistakeContext.legalLine(start, known), shownFirst)
        lineJob = viewModelScope.launch {
            var moves = MistakeContext.legalLine(start, known)
            if (moves.size < minimum && engine != null) {
                // Too short a line: Stockfish finds what follows.
                lineLoading = true
                try {
                    val from = moves.fold(start) { p, m -> p.play(m) }
                    moves = moves + MistakeContext.legalLine(from, engine.evaluate(from).line, MistakeContext.LINE_PLIES - moves.size)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: EngineException) {
                    // The line known is shown as it is.
                } finally {
                    lineLoading = false
                }
            }
            line = ShownLine(kind, start, moves, shownFirst)
            // The line plays by itself, move after move.
            while (true) {
                val shown = line ?: break
                if (shown.shown >= shown.moves.size) break
                delay(LINE_STEP_MS)
                line = shown.copy(shown = shown.shown + 1)
            }
        }
    }

    /** One move back or forth in the line shown. */
    fun stepLine(forward: Boolean) {
        val shown = line ?: return
        lineJob?.cancel()
        line = shown.copy(shown = (shown.shown + if (forward) 1 else -1).coerceIn(0, shown.moves.size))
    }

    /** Back to the question or its answer. */
    fun closeLine() {
        lineJob?.cancel()
        line = null
        lineLoading = false
    }

    fun next() {
        if (stage != DrillStage.RIGHT && stage != DrillStage.WRONG) return
        job?.cancel()
        closeLine()
        index++
        ask()
    }

    /** Back to the list; the answers given are kept. */
    fun close() {
        job?.cancel()
        closeLine()
        stage = DrillStage.IDLE
        current = null
        answer = null
        number = 0
        total = 0
    }

    private fun found(move: Move, alternative: Boolean) {
        val review = current ?: return
        answer = move
        this.alternative = alternative
        record(review, tries == 0 && !hinted)
        sounds.play(Sound.CORRECT)
        stage = DrillStage.RIGHT
        // The daily review goes on by itself after a right answer; a retry leaves time for the lines.
        if (mode == DrillMode.DUE) {
            job = viewModelScope.launch {
                delay(RIGHT_DELAY_MS)
                if (stage == DrillStage.RIGHT && line == null) next()
            }
        }
    }

    private fun wrongTry(move: Move, refutation: List<Move>) {
        val review = current ?: return
        tries++
        lastTry = move
        tryLine = refutation
        answer = move
        record(review, false)
        sounds.play(Sound.WRONG)
        stage = if (tries >= ReviewDrill.MAX_TRIES) DrillStage.WRONG else DrillStage.ASKING
    }

    /** The first answer on a position decides its schedule; a missed one comes back at the end. */
    private fun record(review: StoredReview, right: Boolean) {
        if (recorded) return
        recorded = true
        val card = queue.getOrNull(index)
        val firstAnswer = review.key !in missed
        if (card?.stored == true) {
            // Out of the due list, a position found stays where it is; a miss brings it back.
            val due = review.schedule.isDue(profiles.now())
            if (!right || due || mode == DrillMode.DUE) {
                val updated = profiles.answerReview(review, right)
                if (updated.isLearned && !review.isLearned) learned++
            }
        }
        if (right && firstAnswer) firstTry++
        if (!right && missed.add(review.key)) {
            queue += DrillCard(profiles.profile.reviews.firstOrNull { it.key == review.key }?.copy(context = review.context) ?: review, card?.stored ?: false)
            total = queue.size
        }
    }

    private fun ask() {
        val card = queue.getOrNull(index)
        val review = card?.review
        val start = review?.let { runCatching { Position.fromFen(it.fen) }.getOrNull() }
        if (review == null || start == null || !start.isLegal(review.best)) {
            if (review != null) {
                // A damaged review (unreadable position or move): it goes.
                if (card.stored) profiles.removeReview(review)
                index++
                return ask()
            }
            current = null
            answer = null
            stage = DrillStage.DONE
            return
        }
        current = review
        position = start
        answer = null
        alternative = false
        tries = 0
        lastTry = null
        tryLine = emptyList()
        hinted = false
        recorded = false
        line = null
        number = index + 1
        total = queue.size
        // A second pass on a missed position goes straight to the question.
        val context = review.context
        val leadStart = context.leadFen?.let { runCatching { Position.fromFen(it) }.getOrNull() }
        val lead = leadStart?.let { MistakeContext.legalLine(it, context.lead, MistakeContext.LEAD_PLIES) }.orEmpty()
        val reaches = leadStart != null && lead.size == context.lead.size &&
            ReviewDrill.positionKey(lead.fold(leadStart) { p, m -> p.play(m) }.toFen()) == review.key
        if (leadStart == null || lead.isEmpty() || !reaches || review.key in missed) {
            endContext()
            return
        }
        stage = DrillStage.CONTEXT
        contextPosition = leadStart
        contextMove = null
        job = viewModelScope.launch {
            delay(CONTEXT_STEP_MS)
            var shown: Position = leadStart
            for (move in lead) {
                shown = shown.play(move)
                contextPosition = shown
                contextMove = move
                delay(CONTEXT_STEP_MS)
            }
            endContext()
        }
    }

    private fun endContext() {
        val review = current ?: return
        contextPosition = null
        contextMove = review.context.lead.lastOrNull()
        stage = DrillStage.ASKING
    }

    override fun onCleared() {
        job?.cancel()
        lineJob?.cancel()
        explorer?.close()
    }

    companion object {
        /** Time a right answer stays on the board before the next position, in the daily review. */
        const val RIGHT_DELAY_MS = 900L

        /** Time each move of the game stays on the board before the question. */
        const val CONTEXT_STEP_MS = 650L

        /** Time each move of a line shown stays on the board. */
        const val LINE_STEP_MS = 900L
    }
}
