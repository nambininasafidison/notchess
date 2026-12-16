package app.chesscoach.ui.play

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import app.chesscoach.core.Game
import app.chesscoach.core.GameResult
import app.chesscoach.core.Move
import app.chesscoach.core.PlayedMove
import app.chesscoach.core.Position
import app.chesscoach.core.Side

/** Ce que l'écran de l'échiquier libre affiche. */
data class FreeBoardState(
    val position: Position,
    val moves: List<PlayedMove>,
    val lastMove: Move?,
    val result: GameResult?,
    val orientation: Side,
) {
    val canUndo: Boolean get() = moves.isNotEmpty()
}

/** Partie libre : on joue les deux camps. Survit aux changements de configuration. */
class FreeBoardViewModel : ViewModel() {
    private var game = Game()
    private var orientation = Side.WHITE

    var state by mutableStateOf(snapshot())
        private set

    fun play(move: Move) {
        if (game.play(move)) publish()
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
