package app.notchess.core.online

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.PieceType
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares

/**
 * An online game seen from the player's side: the last state sent by Lichess, and the
 * moment it arrived, so that the clocks count down on the phone between two updates.
 */
data class OnlineGame(
    val full: GameFull,
    /** The player's color. */
    val me: Side,
    val state: BoardState = full.state,
    /** When [state] arrived, in ms on the phone's clock. */
    val stateAtMs: Long,
) {
    val id: String get() = full.id

    val opponent: LichessPlayer get() = if (me == Side.WHITE) full.black else full.white
    val player: LichessPlayer get() = if (me == Side.WHITE) full.white else full.black

    val startPosition: Position by lazy {
        full.initialFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START
    }

    /** The moves replayed on the board; stops at a move it cannot read. */
    val moves: List<PlayedMove> by lazy {
        val list = ArrayList<PlayedMove>()
        var position = startPosition
        for (uci in state.moves) {
            val move = resolveUci(position, uci) ?: break
            val after = position.play(move)
            list.add(PlayedMove(move, position.toSan(move), position, after))
            position = after
        }
        list
    }

    val position: Position get() = moves.lastOrNull()?.after ?: startPosition
    val lastMove: Move? get() = moves.lastOrNull()?.move

    val isOver: Boolean get() = state.status.isOver
    val isMyTurn: Boolean get() = !isOver && position.sideToMove == me

    /** The clocks run once both players have made their first move (as on Lichess). */
    val runningClock: Side? get() = if (!isOver && state.status == GameStatus.STARTED && state.moves.size >= 2) position.sideToMove else null

    /** Time left on [side]'s clock at [nowMs], counted down since the last state; null without a clock. */
    fun remainingMs(side: Side, nowMs: Long): Long? {
        val base = (if (side == Side.WHITE) state.whiteMs else state.blackMs) ?: return null
        return if (runningClock == side) (base - (nowMs - stateAtMs)).coerceAtLeast(0) else base.coerceAtLeast(0)
    }

    /** Before both players have moved, the game can still be aborted (it then counts for nothing). */
    val canAbort: Boolean get() = !isOver && state.moves.size < 2

    /**
     * A takeback asked for, as Lichess sends it (it sends a new state whenever a request is
     * made, answered or withdrawn, so the state is always up to date).
     */
    val takebackAskedByOpponent: Boolean get() = !isOver && state.asksTakeback(me.opposite)
    val takebackAskedByMe: Boolean get() = !isOver && state.asksTakeback(me)

    /** A takeback can be asked once both players have moved, and while none is pending. */
    val canAskTakeback: Boolean get() = !isOver && state.moves.size >= 2 && !state.whiteAsksTakeback && !state.blackAsksTakeback

    /** The player's score once the game is over (1, 0.5 or 0); null while it goes on or if it was aborted. */
    val myScore: Double?
        get() = when {
            !isOver -> null
            state.status == GameStatus.ABORTED || state.status == GameStatus.NO_START -> null
            state.winner == me -> 1.0
            state.winner != null -> 0.0
            else -> 0.5
        }

    /** A new state from the stream. */
    fun update(newState: BoardState, atMs: Long): OnlineGame = copy(state = newState, stateAtMs = atMs)

    /** How the game ended, once it is over; null while it goes on or if it was aborted. */
    val result: GameResult?
        get() {
            if (myScore == null) return null
            val winner = state.winner
            val outcome = winner?.let(Outcome::winner) ?: Outcome.DRAW
            val reason = when (state.status) {
                GameStatus.MATE -> EndReason.CHECKMATE
                GameStatus.STALEMATE -> EndReason.STALEMATE
                GameStatus.OUT_OF_TIME -> EndReason.TIMEOUT
                GameStatus.INSUFFICIENT_MATERIAL_CLAIM -> EndReason.INSUFFICIENT_MATERIAL
                else -> when {
                    winner != null -> EndReason.RESIGNATION
                    position.hasInsufficientMaterial -> EndReason.INSUFFICIENT_MATERIAL
                    else -> EndReason.AGREEMENT
                }
            }
            return GameResult(outcome, reason)
        }

    /** This game for the coach's analysis and the history, once it is over. */
    fun toAnalysable(): AnalysableGame = AnalysableGame(
        key = "${GameSource.LICHESS.key}:$id",
        startFen = full.initialFen,
        moves = moves.map { it.move },
        playerSide = me,
        opponent = opponent.name,
        result = result,
        white = full.white.name,
        black = full.black.name,
        whiteElo = full.white.rating,
        blackElo = full.black.rating,
        timeControl = full.timeControl,
    )

    companion object {
        /**
         * The move [uci] in [position], or null if it is not legal. Castling written as the
         * king taking its own rook (e1h1, as some servers do) is understood too.
         */
        fun resolveUci(position: Position, uci: String): Move? {
            val move = runCatching { Move.fromUci(uci) }.getOrNull() ?: return null
            if (position.isLegal(move)) return move
            val king = position.pieceAt(move.from) ?: return null
            val rook = position.pieceAt(move.to) ?: return null
            if (king.type != PieceType.KING || rook.type != PieceType.ROOK || rook.side != king.side) return null
            val kingSide = Squares.file(move.to) > Squares.file(move.from)
            return position.legalMovesFrom(move.from).firstOrNull {
                position.isCastling(it) && (Squares.file(it.to) > Squares.file(it.from)) == kingSide
            }
        }
    }
}
