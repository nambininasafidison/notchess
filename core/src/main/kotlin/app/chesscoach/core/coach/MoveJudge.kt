package app.chesscoach.core.coach

import app.chesscoach.core.Move

/** Verdict du coach sur un coup joué. */
data class MoveJudgement(
    val played: Move,
    val quality: MoveQuality,
    /** Chances de gain du joueur avant le coup (avec le meilleur jeu), 0 à 100. */
    val winBefore: Double,
    /** Chances de gain du joueur après le coup joué, 0 à 100. */
    val winAfter: Double,
    /** Le coup que le moteur aurait joué. */
    val bestMove: Move?,
    /** La meilleure réponse adverse au coup joué : ce qu'il fallait craindre. */
    val refutation: Move?,
    /** Évaluation après le coup, du point de vue du joueur. */
    val scoreAfter: Score,
) {
    val winPercentLoss: Double get() = (winBefore - winAfter).coerceAtLeast(0.0)
    val accuracy: Double get() = Accuracy.ofMove(winPercentLoss)
}

object MoveJudge {
    /**
     * @param scoreBefore évaluation de la position avant le coup, du point de vue du joueur.
     * @param bestMove meilleur coup du moteur dans cette position.
     * @param scoreAfterForOpponent évaluation après le coup, du point de vue de l'adversaire
     *   (c'est à lui de jouer), telle que le moteur la renvoie.
     * @param bestReply meilleure réponse adverse trouvée par le moteur.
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
     * Juge un coup qui termine la partie (mat, pat, nulle) : il n'y a plus rien à analyser
     * après lui. [playerScore] vaut 1 si le joueur gagne, 0,5 pour une nulle.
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
