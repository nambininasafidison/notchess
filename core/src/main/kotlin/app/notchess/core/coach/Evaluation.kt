package app.notchess.core.coach

import app.notchess.core.Language
import kotlin.math.exp

/**
 * Engine evaluation, always from the point of view of the side to move
 * (as Stockfish reports it over UCI).
 */
sealed interface Score {
    /** Advantage in hundredths of a pawn. */
    data class Centipawns(val value: Int) : Score

    /** Mate in [moves] moves; negative if the side to move gets mated. 0 = already mated. */
    data class Mate(val moves: Int) : Score

    /** The same evaluation seen by the other side. */
    fun negate(): Score = when (this) {
        is Centipawns -> Centipawns(-value)
        is Mate -> Mate(-moves)
    }

    /** Winning chances (0 to 100) for the reference side. */
    fun winPercent(): Double = when (this) {
        is Centipawns -> WinChances.fromCentipawns(value)
        is Mate -> if (moves > 0) 100.0 else 0.0
    }

    /** Short text: "+1.3", "−0.6", "M3" in English; "+1,3", "−0,6", "M3" in French. */
    fun display(language: Language): String = when (this) {
        is Centipawns -> {
            val pawns = value / 100.0
            val sign = if (value > 0) "+" else if (value < 0) "−" else ""
            val digits = String.format(java.util.Locale.ROOT, "%.1f", kotlin.math.abs(pawns))
            sign + if (language == Language.FRENCH) digits.replace('.', ',') else digits
        }
        is Mate -> if (moves >= 0) "M${moves}" else "−M${-moves}"
    }
}

/** Centipawns → winning chances percentage (same curve as Lichess). */
object WinChances {
    private const val K = 0.00368208

    fun fromCentipawns(cp: Int): Double {
        val c = cp.coerceIn(-1000, 1000)
        return 50.0 + 50.0 * (2.0 / (1.0 + exp(-K * c)) - 1.0)
    }
}

/**
 * Quality of a move, from best to worst, as chess sites rate them. The entry names are
 * saved (games, reviews): never rename them.
 */
enum class MoveQuality(private val english: String, private val french: String, val symbol: String) {
    /** Sacrifice approved by Stockfish (see [Brilliance]). */
    BRILLIANT("Brilliant move", "Coup brillant", "!!"),

    /** The only good move: every other one gives away a large part of the advantage. */
    GREAT("Great move", "Coup remarquable", "!"),
    BEST("Best move", "Meilleur coup", "★"),
    EXCELLENT("Excellent", "Excellent", "👍"),
    GOOD("Good move", "Bon coup", "✓"),

    /** A known opening move ([OpeningBook]). */
    BOOK("Book move", "Coup théorique", "📖"),
    INACCURACY("Inaccuracy", "Imprécision", "?!"),
    MISTAKE("Mistake", "Erreur", "?"),

    /** The opponent's error went unpunished: the chance it gave was let go. */
    MISS("Miss", "Occasion manquée", "✕"),
    BLUNDER("Blunder", "Gaffe", "??");

    /** Name shown to the player. */
    fun label(language: Language): String = language.pick(english, french)

    val isError: Boolean get() = this == INACCURACY || this == MISTAKE || this == MISS || this == BLUNDER

    /** An error worth a review: the position comes back until the right move is found. */
    val isReview: Boolean get() = this == MISTAKE || this == MISS || this == BLUNDER

    companion object {
        /**
         * Classifies a move by the loss of winning chances (in percentage points)
         * it causes compared with the best move.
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

/** Accuracy of a move and of a game (0 to 100). */
object Accuracy {
    /** Accuracy of a move from its loss of winning chances. */
    fun ofMove(winPercentLoss: Double): Double {
        val loss = winPercentLoss.coerceAtLeast(0.0)
        return (103.1668 * exp(-0.04354 * loss) - 3.1669 + 1.0).coerceIn(0.0, 100.0)
    }

    /**
     * Accuracy of a game: the average of the arithmetic and harmonic means, so that
     * a few blunders weigh more than a run of good moves.
     */
    fun ofGame(moveAccuracies: List<Double>): Double {
        if (moveAccuracies.isEmpty()) return 100.0
        val mean = moveAccuracies.average()
        val harmonic = moveAccuracies.size / moveAccuracies.sumOf { 1.0 / it.coerceAtLeast(1.0) }
        return ((mean + harmonic) / 2.0).coerceIn(0.0, 100.0)
    }
}
