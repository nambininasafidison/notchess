package app.notchess.core.course

import app.notchess.core.Game
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.AdaptiveOpponent
import app.notchess.core.coach.Candidate
import app.notchess.core.coach.EngineSettings
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.SearchRequest
import kotlin.random.Random

/** Why a play-out ended. */
enum class PlayOutReason(val success: Boolean) {
    /** The player gave mate. */
    MATE_GIVEN(true),

    /** The player promoted a pawn and kept the new piece. */
    PROMOTED(true),

    /** The player held: a draw, or every move survived. */
    HELD(true),

    /** The player was mated. */
    MATED(false),

    /** A draw, when a win was needed. */
    DRAWN(false),

    /** No moves left before the goal was reached. */
    OUT_OF_MOVES(false),

    /** The promoted piece was taken at once. */
    PIECE_LOST(false),

    /** No pawn left to promote. */
    NO_PAWNS(false),

    /** The opponent promoted and kept the new piece. */
    OPPONENT_PROMOTED(false),

    /** The player gave up. */
    RESIGNED(false),
}

/**
 * A [LessonStep.PlayOut] being played: the game from the step's position and the
 * referee of its goal. The app plays the engine's moves with [play] too; the
 * player's side is the side to move in the step's position.
 */
class PlayOutGame(val step: LessonStep.PlayOut) {
    val start: Position = Position.fromFen(step.fen)
    val playerSide: Side = start.sideToMove
    val game = Game(start)

    val position: Position get() = game.position
    val lastMove: Move? get() = game.lastMove?.move

    /** Moves played by the player so far. */
    var playerMoves: Int = 0
        private set

    /** How the play-out ended; null while it goes on. */
    var outcome: PlayOutReason? = null
        private set

    val isOver: Boolean get() = outcome != null
    val isPlayerTurn: Boolean get() = !isOver && game.sideToMove == playerSide
    val movesLeft: Int get() = (step.maxMoves - playerMoves).coerceAtLeast(0)

    /** Square of a piece just promoted by the player, until it survives the reply. */
    private var promotedBy: Int? = null

    /** Square of a piece just promoted by the opponent, until the player takes it. */
    private var promotedAgainst: Int? = null

    /** Plays a move of either side (the side to move) and checks the goal; null while it goes on. */
    fun play(move: Move): PlayOutReason? {
        if (isOver) return outcome
        val mover = game.sideToMove
        require(game.play(move)) { "illegal move ${move.uci}" }
        val result = if (mover == playerSide) afterPlayer(move) else afterOpponent(move)
        outcome = result
        return result
    }

    fun resign() {
        if (!isOver) outcome = PlayOutReason.RESIGNED
    }

    private fun afterPlayer(move: Move): PlayOutReason? {
        playerMoves++
        game.result?.let { return ended(it.outcome) }
        when (step.goal) {
            PlayGoal.MATE -> if (playerMoves >= step.maxMoves) return PlayOutReason.OUT_OF_MOVES
            PlayGoal.PROMOTE -> {
                if (move.promotion != null) {
                    promotedBy = move.to
                    return null
                }
                if (!hasPawns(playerSide)) return PlayOutReason.NO_PAWNS
                if (playerMoves >= step.maxMoves) return PlayOutReason.OUT_OF_MOVES
            }
            PlayGoal.DRAW -> {
                val against = promotedAgainst
                promotedAgainst = null
                if (against != null && move.to != against) return PlayOutReason.OPPONENT_PROMOTED
            }
        }
        return null
    }

    private fun afterOpponent(move: Move): PlayOutReason? {
        val promoted = promotedBy
        promotedBy = null
        if (promoted != null && move.to == promoted) return PlayOutReason.PIECE_LOST
        if (step.goal == PlayGoal.PROMOTE && promoted == null && !hasPawns(playerSide)) return PlayOutReason.NO_PAWNS
        game.result?.let { return ended(it.outcome) }
        when (step.goal) {
            PlayGoal.MATE -> Unit
            PlayGoal.PROMOTE -> if (promoted != null) return PlayOutReason.PROMOTED
            PlayGoal.DRAW -> {
                if (move.promotion != null) {
                    promotedAgainst = move.to
                    return null
                }
                if (playerMoves >= step.maxMoves) return PlayOutReason.HELD
            }
        }
        return null
    }

    /** The game ended by itself (mate, stalemate, repetition…). */
    private fun ended(outcome: Outcome): PlayOutReason = when (outcome) {
        Outcome.DRAW -> if (step.goal == PlayGoal.DRAW) PlayOutReason.HELD else PlayOutReason.DRAWN
        // Whatever the goal, a mate reaches it (better than a promotion or a draw).
        Outcome.winner(playerSide) -> PlayOutReason.MATE_GIVEN
        else -> PlayOutReason.MATED
    }

    private fun hasPawns(side: Side): Boolean =
        (0 until 64).any { position.pieceAt(it)?.let { p -> p.type == PieceType.PAWN && p.side == side } == true }
}

/** The engine's moves in a play-out, at the step's strength. */
object PlayOutEngine {
    /**
     * The engine's reply after [moves] from [startFen], played at [elo] like the game's
     * opponent (a weak engine picks among several moves); null if it has none.
     */
    suspend fun reply(engine: ChessEngine, startFen: String, moves: List<String>, elo: Int, random: Random = Random.Default): Move? {
        var position = Position.fromFen(startFen)
        for (uci in moves) position = position.playUci(uci) ?: return null
        if (position.legalMoves.isEmpty()) return null
        val settings = EngineSettings.forElo(elo)
        val result = engine.search(SearchRequest(startFen, moves, settings.limits(), settings.options()))
        val picked = if (settings.limitStrength) {
            result.bestMove
        } else {
            val candidates = result.lines.mapNotNull { line -> line.firstMove?.let { Candidate(it, line.score) } }
            AdaptiveOpponent.pick(candidates, settings, random) ?: result.bestMove
        }
        return picked?.takeIf { position.isLegal(it) }
            ?: result.bestMove?.takeIf { position.isLegal(it) }
            ?: position.legalMoves.first()
    }
}
