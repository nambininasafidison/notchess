package app.chesscoach.core.coach

import app.chesscoach.core.Move

/** The coach's verdict on a played move. */
data class MoveJudgement(
    val played: Move,
    val quality: MoveQuality,
    /** Player's winning chances before the move (with best play), 0 to 100. */
    val winBefore: Double,
    /** Player's winning chances after the played move, 0 to 100. */
    val winAfter: Double,
    /** The move the engine would have played. */
    val bestMove: Move?,
    /** The opponent's best reply to the played move: what to fear. */
    val refutation: Move?,
    /** Evaluation after the move, from the player's point of view. */
    val scoreAfter: Score,
) {
    val winPercentLoss: Double get() = (winBefore - winAfter).coerceAtLeast(0.0)
    val accuracy: Double get() = Accuracy.ofMove(winPercentLoss)
}

object MoveJudge {
    /**
     * @param scoreBefore evaluation of the position before the move, from the player's point of view.
     * @param bestMove the engine's best move in that position.
     * @param scoreAfterForOpponent evaluation after the move, from the opponent's point of view
     *   (the opponent is to move), as the engine reports it.
     * @param bestReply the opponent's best reply found by the engine.
     */
    fun judge(
        played: Move,
        scoreBefore: Score,
        bestMove: Move?,
        scoreAfterForOpponent: Score,
        bestReply: Move?,
    ): MoveJudgement {
        val scoreAfter = scoreAfterForOpponent.negate()
        val winBefore = scoreBefore.winPercent()
        val winAfter = scoreAfter.winPercent()
        val isBest = bestMove != null && bestMove == played
        val quality = MoveQuality.classify((winBefore - winAfter).coerceAtLeast(0.0), isBest)
        return MoveJudgement(
            played = played,
            quality = quality,
            winBefore = winBefore,
            winAfter = winAfter,
            bestMove = bestMove,
            refutation = bestReply,
            scoreAfter = scoreAfter,
        )
    }

    /**
     * Judges a move that ends the game (mate, stalemate, draw): there is nothing left to
     * analyse after it. [playerScore] is 1 if the player wins, 0.5 for a draw.
     */
    fun judgeFinal(
        played: Move,
        scoreBefore: Score,
        bestMove: Move?,
        playerScore: Double,
    ): MoveJudgement {
        val winBefore = scoreBefore.winPercent()
        val winAfter = playerScore * 100.0
        val isBest = (bestMove != null && bestMove == played) || playerScore == 1.0
        val quality = MoveQuality.classify((winBefore - winAfter).coerceAtLeast(0.0), isBest)
        val scoreAfter = when {
            playerScore >= 1.0 -> Score.Mate(1)
            playerScore <= 0.0 -> Score.Mate(-1)
            else -> Score.Centipawns(0)
        }
        return MoveJudgement(played, quality, winBefore, winAfter, bestMove, null, scoreAfter)
    }
}
