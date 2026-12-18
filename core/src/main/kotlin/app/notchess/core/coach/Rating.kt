package app.notchess.core.coach

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** The Elo scale: the expected score between two ratings, and the bounds of a rating. */
object Elo {
    const val INITIAL = 800
    const val MIN = 100
    const val MAX = 4000

    /** Expected score (0 to 1) of [rating] against [opponent]. */
    fun expectedScore(rating: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - rating) / 400.0))
}

/**
 * Glicko-2 (Mark Glickman, 2012), the system Lichess uses: a rating, how sure it is
 * (the deviation) and how steady the player is (the volatility). A new or returning
 * player moves fast; a steady one settles; a player who suddenly beats every
 * expectation sees their volatility, then their pace, rise on its own.
 *
 * Every opponent is an engine level whose strength was measured ([EngineLadder]), so
 * the rating reads on that same scale, without inflation.
 */
object Glicko {
    /** Glicko-2's internal unit: 400 / ln 10. */
    const val SCALE = 173.7178

    /** How fast the volatility may change (Lichess: 0.75). */
    const val TAU = 0.75

    const val INITIAL_DEVIATION = 350.0
    const val MIN_DEVIATION = 45.0
    const val MAX_DEVIATION = 350.0
    const val INITIAL_VOLATILITY = 0.09
    const val MAX_VOLATILITY = 0.1

    /** Above this deviation, the rating is still provisional (Lichess shows a "?"). */
    const val PROVISIONAL_DEVIATION = 110.0

    /**
     * The trend: when results stay on one side of what the rating expects (a momentum
     * beyond [TREND_DEADBAND]), the player's strength is moving, and the rating's
     * uncertainty widens by [TREND_GAIN] (Glicko-2 units per unit of momentum) to follow
     * it. One game per rating period leaves Glicko-2's own volatility almost still, so a
     * fast learner would trail far behind; a steady player is left as Glicko-2 rates them.
     */
    const val TREND_GAIN = 4.0
    const val TREND_DEADBAND = 0.2

    /** Rating periods per day away: the deviation grows back while the player is away (Lichess). */
    const val PERIODS_PER_DAY = 0.21436

    private const val CONVERGENCE = 1e-6
    private const val DAY_MS = 86_400_000.0

    /** The deviation after [idleMs] without a rated game. */
    fun idleDeviation(deviation: Double, volatility: Double, idleMs: Long): Double {
        if (idleMs <= 0) return deviation
        val periods = idleMs / DAY_MS * PERIODS_PER_DAY
        return sqrt(deviation * deviation + volatility * volatility * SCALE * SCALE * periods).coerceAtMost(MAX_DEVIATION)
    }

    /** The expected score against [opponent], given both ratings' uncertainty. */
    fun expectedScore(rating: Double, opponent: Double, opponentDeviation: Double): Double {
        val g = g(opponentDeviation / SCALE)
        return 1.0 / (1.0 + exp(-g * (rating - opponent) / SCALE))
    }

    /** One result of a rating period. */
    data class Result(val opponent: Double, val opponentDeviation: Double, val score: Double)

    /** The new rating, deviation and volatility after one game, which is one rating period. */
    fun update(
        rating: Double,
        deviation: Double,
        volatility: Double,
        opponent: Double,
        opponentDeviation: Double,
        score: Double,
        trend: Double = 0.0,
    ): Triple<Double, Double, Double> =
        update(rating, deviation, volatility, listOf(Result(opponent, opponentDeviation, score)), trend = trend)

    /**
     * The new rating, deviation and volatility after a rating period of [results];
     * [trend] widens the uncertainty further (see [TREND_GAIN]).
     */
    fun update(
        rating: Double,
        deviation: Double,
        volatility: Double,
        results: List<Result>,
        tau: Double = TAU,
        trend: Double = 0.0,
    ): Triple<Double, Double, Double> {
        val mu = (rating - 1500.0) / SCALE
        val phi = deviation / SCALE
        var information = 0.0
        var surprise = 0.0
        for (r in results) {
            val g = g(r.opponentDeviation / SCALE)
            val e = 1.0 / (1.0 + exp(-g * (mu - (r.opponent - 1500.0) / SCALE)))
            information += g * g * e * (1 - e)
            surprise += g * (r.score - e)
        }
        val v = 1.0 / information
        val delta = v * surprise
        val sigma = newVolatility(phi, volatility, v, delta, tau).coerceAtMost(MAX_VOLATILITY)
        val phiStar = sqrt(phi * phi + sigma * sigma + trend * trend)
        val newPhi = 1.0 / sqrt(1.0 / (phiStar * phiStar) + 1.0 / v)
        val newMu = mu + newPhi * newPhi * surprise
        val newDeviation = (newPhi * SCALE).coerceIn(MIN_DEVIATION, MAX_DEVIATION)
        val newRating = (newMu * SCALE + 1500.0).coerceIn(Elo.MIN.toDouble(), Elo.MAX.toDouble())
        return Triple(newRating, newDeviation, sigma)
    }

    private fun g(phi: Double): Double = 1.0 / sqrt(1.0 + 3.0 * phi * phi / (Math.PI * Math.PI))

    /** Step 5 of Glicko-2: the new volatility, by the Illinois algorithm. */
    private fun newVolatility(phi: Double, sigma: Double, v: Double, delta: Double, tau: Double): Double {
        val a = ln(sigma * sigma)
        val tau2 = tau * tau
        fun f(x: Double): Double {
            val ex = exp(x)
            val d = phi * phi + v + ex
            return ex * (delta * delta - phi * phi - v - ex) / (2 * d * d) - (x - a) / tau2
        }
        var lower = a
        var upper = if (delta * delta > phi * phi + v) {
            ln(delta * delta - phi * phi - v)
        } else {
            var k = 1
            while (f(a - k * tau) < 0) k++
            a - k * tau
        }
        var fLower = f(lower)
        var fUpper = f(upper)
        var steps = 0
        while (abs(upper - lower) > CONVERGENCE && steps++ < 100) {
            val c = lower + (lower - upper) * fLower / (fUpper - fLower)
            val fC = f(c)
            if (fC * fUpper <= 0) {
                lower = upper
                fLower = fUpper
            } else {
                fLower /= 2
            }
            upper = c
            fUpper = fC
        }
        return exp(lower / 2)
    }
}

/**
 * The player's rating (games against the engine, or puzzles) and what the coach reads
 * from the recent results: [winStreak] and [momentum] choose the next opponent
 * ([nextOpponent]), a notch higher while the player is climbing, and a lasting momentum
 * lets the rating follow a fast learner ([Glicko.TREND_GAIN]).
 */
data class Rating(
    val value: Double = Elo.INITIAL.toDouble(),
    val deviation: Double = Glicko.INITIAL_DEVIATION,
    val volatility: Double = Glicko.INITIAL_VOLATILITY,
    val ratedGames: Int = 0,
    /** Consecutive rated wins. */
    val winStreak: Int = 0,
    /**
     * Recent results minus expected results, smoothed (about the last five games).
     * Positive when the player is stronger than their rating.
     */
    val momentum: Double = 0.0,
    /** When the last rated game was played (epoch ms), 0 if never. */
    val lastRatedAt: Long = 0L,
) {
    /** A rating where only the number is known (a placement, an older save). */
    constructor(elo: Int, ratedGames: Int = 0, winStreak: Int = 0, momentum: Double = 0.0) :
        this(value = elo.toDouble(), ratedGames = ratedGames, winStreak = winStreak, momentum = momentum)

    val elo: Int get() = value.roundToInt()

    /** Not settled yet: few games, or a long time away. */
    val isProvisional: Boolean get() = deviation > Glicko.PROVISIONAL_DEVIATION

    /** The next opponent (or puzzle), raised during a streak or a fast climb. */
    val nextOpponent: Int get() = AdaptiveOpponent.targetElo(elo, winStreak, momentum)

    /**
     * After a rated game against [opponent] (rated [opponentDeviation] sure) with
     * [score] = 1, 0.5 or 0, played at [now] (epoch ms; 0 when time does not matter).
     */
    fun after(opponent: Int, score: Double, opponentDeviation: Double = 0.0, now: Long = 0L): Rating {
        val idle = if (lastRatedAt > 0 && now > lastRatedAt) now - lastRatedAt else 0L
        val (newValue, newDeviation, newVolatility) = Glicko.update(
            rating = value,
            deviation = Glicko.idleDeviation(deviation, volatility, idle),
            volatility = volatility,
            opponent = opponent.toDouble(),
            opponentDeviation = opponentDeviation,
            score = score,
            trend = Glicko.TREND_GAIN * (abs(momentum) - Glicko.TREND_DEADBAND).coerceAtLeast(0.0),
        )
        return copy(
            value = newValue,
            deviation = newDeviation,
            volatility = newVolatility,
            ratedGames = ratedGames + 1,
            winStreak = if (score == 1.0) winStreak + 1 else 0,
            momentum = (1 - MOMENTUM_WEIGHT) * momentum + MOMENTUM_WEIGHT * (score - Elo.expectedScore(elo, opponent)),
            lastRatedAt = if (now > 0) now else lastRatedAt,
        )
    }

    companion object {
        /** Weight of the latest game in [momentum]. */
        const val MOMENTUM_WEIGHT = 0.2
    }
}
