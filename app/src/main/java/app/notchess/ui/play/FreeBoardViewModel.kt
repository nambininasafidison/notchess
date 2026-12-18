package app.notchess.ui.play

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.data.SoundPlayer

/** What the free board screen shows. */
data class FreeBoardState(
    val position: Position,
    val moves: List<PlayedMove>,
    val lastMove: Move?,
    val result: GameResult?,
    val orientation: Side,
) {
    val canUndo: Boolean get() = moves.isNotEmpty()
}

/** Free game: one player, or two on the same phone, plays both sides. Survives configuration changes. Each move makes its board sound. */
class FreeBoardViewModel(private val sounds: SoundPlayer = SoundPlayer.SILENT) : ViewModel() {
    private var game = Game()
    private var orientation = Side.WHITE

    var state by mutableStateOf(snapshot())
        private set

    fun play(move: Move) {
        val before = game.position
        if (game.play(move)) {
            sounds.play(Sound.forMove(before, move))
            publish()
        }
    }

    fun undo() {
        game.undo()
        publish()
    }

    fun flip() {
        orientation = orientation.opposite
        publish()
    }

    fun restart() {
        game = Game()
        publish()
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
    )
}
