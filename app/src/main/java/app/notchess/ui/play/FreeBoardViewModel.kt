package app.notchess.ui.play

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.online.TimeControl
import app.notchess.core.play.ChessClock
import app.notchess.core.play.ClockState
import app.notchess.core.play.MonotonicTime
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.data.GameHistoryRepository
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the free board screen shows. */
data class FreeBoardState(
    val position: Position,
    val moves: List<PlayedMove>,
    val lastMove: Move?,
    val result: GameResult?,
    val orientation: Side,
    /** Both players' time, null for a game without a clock. */
    val clock: ClockState? = null,
    /** The finished game in the history, for its report. */
    val reportId: Long? = null,
) {
    /** A move can be taken back: not once the game is over, nor against the clock. */
    val canUndo: Boolean get() = moves.isNotEmpty() && result == null && clock == null

    val isOver: Boolean get() = result != null
}

/**
 * Free game: one player, or two on the same phone, plays both sides, with or without a
 * clock ([clockControl], read at each new game). Survives configuration changes. Each move
 * makes its board sound. A finished game goes to the history, where its report is analysed
 * when it is opened.
 */
class FreeBoardViewModel(
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    /** Where finished games are kept; null to keep none. */
    private val history: GameHistoryRepository? = null,
    /** The clock of the next game, null for none. */
    private val clockControl: () -> TimeControl? = { null },
    /** Wall-clock time, for the history. */
    private val now: () -> Long = System::currentTimeMillis,
    /** Monotonic milliseconds, for the clock. */
    private val ticks: () -> Long = MonotonicTime::now,
) : ViewModel() {
    private var game = Game()
    private var orientation = Side.WHITE
    private var clock: ChessClock? = clockControl()?.let(::ChessClock)
    private var watcher: Job? = null
    private var reportId: Long? = null

    var state by mutableStateOf(snapshot())
        private set

    fun play(move: Move) {
        val before = game.position
        if (!game.play(move)) return
        sounds.play(Sound.forMove(before, move))
        clock?.let { c ->
            c.press(before.sideToMove, ticks())
            watch()
        }
        if (game.isOver) finish()
        publish()
    }

    fun undo() {
        if (!state.canUndo) return
        game.undo()
        publish()
    }

    fun flip() {
        orientation = orientation.opposite
        publish()
    }

    /** [side] resigns: the other wins. */
    fun resign(side: Side) {
        if (game.isOver) return
        game.resign(side)
        finish()
        publish()
    }

    fun agreeDraw() {
        if (game.isOver) return
        game.agreeDraw()
        finish()
        publish()
    }

    /** A new game from the start, with the clock chosen for the next game. */
    fun restart() {
        watcher?.cancel()
        game = Game()
        clock = clockControl()?.let(::ChessClock)
        reportId = null
        publish()
    }

    /** Checks the running side's time until it runs out or the clock stops. */
    private fun watch() {
        watcher?.cancel()
        watcher = viewModelScope.launch {
            while (true) {
                val c = clock ?: return@launch
                val side = c.running ?: return@launch
                val left = c.remaining(side, ticks())
                if (left <= 0) {
                    game.timeout(side)
                    finish()
                    publish()
                    return@launch
                }
                delay(left.coerceIn(20, 250))
            }
        }
    }

    /** The game is over: the clock stops and the game goes to the history. */
    private fun finish() {
        // Stopped, the clock has no running side: the watcher ends by itself.
        clock?.stop(ticks())
        val result = game.result ?: return
        val h = history ?: return
        if (game.moves.isEmpty() || reportId != null) return
        val record = GameRecord(
            finishedAt = now(),
            playerSide = Side.WHITE,
            opponentElo = 0,
            result = result,
            moves = game.moves.map { it.move },
            startFen = null,
            accuracy = null,
            rated = false,
            analysed = false,
            kind = GameKind.FREE_BOARD,
            timeControl = clock?.control,
        )
        reportId = h.add(record).id
    }

    private fun publish() {
        state = snapshot()
    }

    private fun snapshot() = FreeBoardState(
        position = game.position,
        moves = game.moves.toList(),
        lastMove = game.lastMove?.move,
        result = game.result,
        orientation = orientation,
        clock = clock?.state(ticks()),
        reportId = reportId,
    )

    override fun onCleared() {
        watcher?.cancel()
    }
}
