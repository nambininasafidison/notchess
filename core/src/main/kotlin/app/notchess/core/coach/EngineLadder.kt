package app.notchess.core.coach

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Every opponent level the app can play, each with its strength as measured by
 * tools/calibrate_elo.py: thousands of games between these levels and Stockfish's own
 * calibrated levels, fitted to one Elo scale (maximum likelihood, like BayesElo).
 *
 * The scale is Stockfish's: its UCI_Elo levels 1320 to 2700 are the anchors, fitted by
 * the Stockfish team against engines rated on CCRL blitz. With the app's budget of
 * nodes each of them reaches the depth where it picks its move, so it plays as it
 * did when it was calibrated. Every other level is measured against the anchors
 * nearest to it, never guessed: below 1320, a shallow search that sometimes picks a
 * weaker move; above 2700, Stockfish at full strength to a fixed depth.
 *
 * A game's opponent is the level closest to the strength asked for, and the player's
 * rating moves by that level's measured strength: what the rating says is what the
 * player has shown against the engine.
 */
object EngineLadder {
    /** One level: its settings, its measured strength and the error of that measure (one standard deviation). */
    data class Level(val elo: Int, val error: Int, val settings: EngineSettings)

    /**
     * Below Stockfish's own range: (depth, candidate moves, temperature in centipawns) and
     * what the level measured.
     */
    private val sampled: List<Pair<Measure, Triple<Int, Int, Double>>> = listOf(
        Measure(354, 89) to Triple(1, 12, 360.0),
        Measure(429, 90) to Triple(1, 12, 310.0),
        Measure(559, 77) to Triple(1, 10, 260.0),
        Measure(640, 84) to Triple(1, 10, 220.0),
        Measure(720, 84) to Triple(2, 9, 275.0),
        Measure(769, 68) to Triple(2, 9, 230.0),
        Measure(877, 69) to Triple(3, 8, 280.0),
        Measure(980, 69) to Triple(2, 9, 160.0),
        Measure(1023, 50) to Triple(3, 8, 200.0),
        Measure(1099, 51) to Triple(4, 7, 240.0),
        Measure(1157, 57) to Triple(4, 7, 205.0),
        Measure(1289, 40) to Triple(3, 7, 130.0),
    )

    /**
     * Stockfish limited to a UCI_Elo: the anchors of the scale (their strength is their
     * label, with no error of ours); the levels between two of them are read between.
     */
    private val skill: List<Pair<Int, Measure>> = listOf(
        1320 to Measure(1320, 0),
        1600 to Measure(1600, 0),
        1900 to Measure(1900, 0),
        2200 to Measure(2200, 0),
        2500 to Measure(2500, 0),
        2700 to Measure(2700, 0),
    )

    /**
     * Stockfish at full strength: depth and what it measured. Deeper searches measured no
     * stronger (within their error) and take seconds a move on a phone: the ladder stops here.
     */
    private val full: List<Pair<Int, Measure>> = listOf(
        7 to Measure(2803, 41),
        8 to Measure(2908, 44),
        9 to Measure(3018, 55),
        10 to Measure(3121, 58),
        12 to Measure(3219, 72),
        14 to Measure(3315, 82),
        16 to Measure(3338, 86),
        18 to Measure(3352, 98),
    )

    /** Spacing of the Stockfish-limited levels read between two measured ones. */
    private const val SKILL_STEP = 20

    private data class Measure(val elo: Int, val error: Int)

    /** Every level, weakest first, each stronger than the one before. */
    val levels: List<Level> by lazy {
        val all = mutableListOf<Level>()
        for ((m, p) in sampled) all += Level(m.elo, m.error, EngineSettings.sampled(m.elo, p.first, p.second, p.third))
        for ((a, b) in skill.zipWithNext()) {
            var label = a.first
            while (label < b.first) {
                val t = (label - a.first).toDouble() / (b.first - a.first)
                val elo = (a.second.elo + t * (b.second.elo - a.second.elo)).roundToInt()
                val error = maxOf(a.second.error, b.second.error)
                all += Level(elo, error, EngineSettings.skill(elo, label))
                label += SKILL_STEP
            }
        }
        skill.last().let { (label, m) -> all += Level(m.elo, m.error, EngineSettings.skill(m.elo, label)) }
        for ((depth, m) in full) all += Level(m.elo, m.error, EngineSettings.full(m.elo, depth))
        all.sortedBy { it.elo }.fold(mutableListOf<Level>()) { kept, level ->
            if (kept.isEmpty() || level.elo > kept.last().elo) kept += level
            kept
        }
    }

    val weakest: Level get() = levels.first()

    /** Stockfish at the deepest search the app plays. */
    val strongest: Level get() = levels.last()

    /** The level closest to [elo] (the weakest or strongest beyond the ladder). */
    fun nearest(elo: Int): Level = levels.minBy { abs(it.elo - elo) }

    /** The measured strength the app plays when asked for [elo]. */
    fun playable(elo: Int): Int = nearest(elo).elo
}
