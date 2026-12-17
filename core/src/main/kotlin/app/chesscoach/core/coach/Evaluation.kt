package app.chesscoach.core.coach

import kotlin.math.exp

/**
 * Évaluation moteur, toujours exprimée du point de vue du camp au trait
 * (comme Stockfish la renvoie en UCI).
 */
sealed interface Score {
    /** Avantage en centièmes de pion. */
    data class Centipawns(val value: Int) : Score

    /** Mat en [moves] coups ; négatif si c'est le camp au trait qui se fait mater. 0 = déjà mat. */
    data class Mate(val moves: Int) : Score

    /** Même évaluation vue par l'autre camp. */
    fun negate(): Score = when (this) {
        is Centipawns -> Centipawns(-value)
        is Mate -> Mate(-moves)
    }

    /** Chances de gain (0 à 100) pour le camp de référence. */
    fun winPercent(): Double = when (this) {
        is Centipawns -> WinChances.fromCentipawns(value)
        is Mate -> if (moves > 0) 100.0 else 0.0
    }

    /** Texte court : « +1,3 », « −0,6 », « M3 ». */
    fun display(): String = when (this) {
        is Centipawns -> {
            val pawns = value / 100.0
            val sign = if (value > 0) "+" else if (value < 0) "−" else ""
            sign + String.format(java.util.Locale.FRANCE, "%.1f", kotlin.math.abs(pawns))
        }
        is Mate -> if (moves >= 0) "M${moves}" else "−M${-moves}"
    }
}

/** Conversion centipions → pourcentage de chances de gain (même courbe que Lichess). */
object WinChances {
    private const val K = 0.00368208

    fun fromCentipawns(cp: Int): Double {
        val c = cp.coerceIn(-1000, 1000)
        return 50.0 + 50.0 * (2.0 / (1.0 + exp(-K * c)) - 1.0)
    }
}

/** Qualité d'un coup, de la meilleure à la pire. */
enum class MoveQuality(val label: String, val symbol: String) {
    /** Sacrifice approuvé par Stockfish (voir [Brilliance]). */
    BRILLIANT("Coup brillant", "!!"),
    BEST("Meilleur coup", "★"),
    EXCELLENT("Excellent", "!"),
    GOOD("Bon coup", "✓"),
    INACCURACY("Imprécision", "?!"),
    MISTAKE("Erreur", "?"),
    BLUNDER("Gaffe", "??");

    val isError: Boolean get() = this == INACCURACY || this == MISTAKE || this == BLUNDER

    companion object {
        /**
         * Classe un coup selon la perte de chances de gain (en points de pourcentage)
         * qu'il cause par rapport au meilleur coup.
         */
        fun classify(winPercentLoss: Double, isEngineBest: Boolean): MoveQuality = when {
            isEngineBest -> BEST
            winPercentLoss < 2.0 -> EXCELLENT
            winPercentLoss < 5.0 -> GOOD
            winPercentLoss < 10.0 -> INACCURACY
            winPercentLoss < 20.0 -> MISTAKE
            else -> BLUNDER
        }
    }
}

/** Précision d'un coup et d'une partie (0 à 100). */
object Accuracy {
    /** Précision d'un coup à partir de la perte de chances de gain. */
    fun ofMove(winPercentLoss: Double): Double {
        val loss = winPercentLoss.coerceAtLeast(0.0)
        return (103.1668 * exp(-0.04354 * loss) - 3.1669 + 1.0).coerceIn(0.0, 100.0)
    }

    /**
     * Précision d'une partie : moyenne de la moyenne arithmétique et de la moyenne
     * harmonique, pour que quelques gaffes pèsent plus qu'une série de bons coups.
     */
    fun ofGame(moveAccuracies: List<Double>): Double {
        if (moveAccuracies.isEmpty()) return 100.0
        val mean = moveAccuracies.average()
        val harmonic = moveAccuracies.size / moveAccuracies.sumOf { 1.0 / it.coerceAtLeast(1.0) }
        return ((mean + harmonic) / 2.0).coerceIn(0.0, 100.0)
    }
}
