package app.notchess.core.coach

import app.notchess.core.Move
import app.notchess.core.engine.SearchLimits
import kotlin.math.exp
import kotlin.random.Random

/**
 * How the engine plays one opponent level, and how strong that level measured
 * ([EngineLadder]). Every limit is a depth or a number of nodes, never a time: the
 * same level plays the same way on any phone, and as it played when it was measured.
 *
 * - Below Stockfish's own weakest level, a shallow search, then a random pick among
 *   several moves (MultiPV), favouring the best ones: the engine makes human-like
 *   mistakes, down to leaving a piece hanging.
 * - Then Stockfish limits itself (UCI_LimitStrength / UCI_Elo) within a fixed budget
 *   of nodes.
 * - At the top, Stockfish at full strength, searching to a fixed depth.
 */
data class EngineSettings(
    /** Measured strength of these settings. */
    val elo: Int,
    val limitStrength: Boolean,
    val uciElo: Int?,
    val depth: Int?,
    val nodes: Long?,
    val multiPv: Int,
    /** Sampling tolerance in centipawns: 0 = always the best move. */
    val samplingTemperatureCp: Double,
) {
    /** UCI options to set during the opponent's search. */
    fun options(): Map<String, String> = buildMap {
        put("Skill Level", "20")
        put("UCI_LimitStrength", limitStrength.toString())
        if (uciElo != null) put("UCI_Elo", uciElo.toString())
        put("MultiPV", multiPv.toString())
    }

    /** Limits of the opponent's search (the time is only a guard against a stuck search). */
    fun limits(): SearchLimits = SearchLimits(depth = depth, nodes = nodes, moveTimeMs = GUARD_MS)

    companion object {
        /** Stockfish's own range for UCI_Elo. */
        const val STOCKFISH_MIN_ELO = 1320
        const val STOCKFISH_MAX_ELO = 3190

        /** Nodes searched by a limited Stockfish: enough for its strength to stop depending on them. */
        const val SKILL_NODES = 150_000L

        /** A search that runs this long is stopped, whatever its limit. */
        const val GUARD_MS = 30_000

        /** Settings of the measured level closest to [elo]. */
        fun forElo(elo: Int): EngineSettings = EngineLadder.nearest(elo).settings

        /** True for the strongest level: Stockfish at the deepest search the app uses. */
        fun isFullStrength(elo: Int): Boolean = elo >= EngineLadder.strongest.elo

        /** A shallow search, then a weighted random pick among [multiPv] moves. */
        fun sampled(elo: Int, depth: Int, multiPv: Int, temperatureCp: Double) = EngineSettings(
            elo = elo, limitStrength = false, uciElo = null, depth = depth, nodes = null,
            multiPv = multiPv, samplingTemperatureCp = temperatureCp,
        )

        /** Stockfish limited to [uciElo]. */
        fun skill(elo: Int, uciElo: Int) = EngineSettings(
            elo = elo, limitStrength = true, uciElo = uciElo, depth = null, nodes = SKILL_NODES,
            multiPv = 1, samplingTemperatureCp = 0.0,
        )

        /** Stockfish at full strength, to [depth]. */
        fun full(elo: Int, depth: Int) = EngineSettings(
            elo = elo, limitStrength = false, uciElo = null, depth = depth, nodes = null,
            multiPv = 1, samplingTemperatureCp = 0.0,
        )

        /** Options for the coach's analysis: full strength, [multiPv] lines. */
        fun analysis(multiPv: Int = 1): Map<String, String> = mapOf(
            "Skill Level" to "20",
            "UCI_LimitStrength" to "false",
            "MultiPV" to multiPv.toString(),
        )
    }
}

/** A candidate move proposed by the engine, with its evaluation (from the side to move). */
data class Candidate(val move: Move, val score: Score)

/**
 * The adaptive opponent: always a little stronger than the player, to pull them up at
 * whatever their pace is. A fast learner gets a much stronger opponent as soon as the
 * results show it; a slow one still meets someone a little above them, but never so
 * far above that the games turn into a wall.
 */
object AdaptiveOpponent {
    /** Usual gap above the player's rating. */
    const val STRETCH = 60

    /** Smallest gap, during a slump: the pull never stops, it only gets gentler. */
    const val MIN_STRETCH = 30

    /** How much a slump narrows the gap per point of negative momentum. */
    const val SLUMP_STEP = 150

    /**
     * What each consecutive win adds to the gap, from the second one on (a single win
     * is not a trend yet), with no cap.
     */
    const val STREAK_STEP = 100

    /** Gap added per point of positive momentum (a momentum of 0.3 adds 180). */
    const val MOMENTUM_STEP = 600

    /**
     * Opponent Elo: one notch above the player; more while the player keeps winning or
     * beating expectations, with no cap, up to Stockfish at full strength; a little less
     * (but still above) while the player is struggling. A strength to aim at: the game
     * is played against the measured level closest to it ([EngineLadder.nearest]).
     */
    fun targetElo(playerElo: Int, winStreak: Int = 0, momentum: Double = 0.0): Int {
        val pull = if (momentum < 0) {
            (STRETCH + SLUMP_STEP * momentum).toInt().coerceAtLeast(MIN_STRETCH)
        } else {
            STRETCH + (MOMENTUM_STEP * momentum).toInt()
        }
        val streak = STREAK_STEP * (winStreak - 1).coerceAtLeast(0)
        return (playerElo + pull + streak).coerceAtLeast(200)
    }

    fun settingsFor(playerElo: Int, winStreak: Int = 0, momentum: Double = 0.0): EngineSettings =
        EngineSettings.forElo(targetElo(playerElo, winStreak, momentum))

    /**
     * Picks a move among the MultiPV candidates: usually the best one, sometimes a
     * weaker one, more often the higher the temperature.
     */
    fun pick(candidates: List<Candidate>, settings: EngineSettings, random: Random = Random.Default): Move? {
        if (candidates.isEmpty()) return null
        if (settings.samplingTemperatureCp <= 0.0 || candidates.size == 1) return candidates.first().move
        val values = candidates.map { centipawnsOf(it.score) }
        val best = values.max()
        val weights = values.map { exp(-(best - it) / settings.samplingTemperatureCp) }
        var r = random.nextDouble() * weights.sum()
        for ((i, w) in weights.withIndex()) {
            r -= w
            if (r <= 0) return candidates[i].move
        }
        return candidates.last().move
    }

    private fun centipawnsOf(score: Score): Double = when (score) {
        is Score.Centipawns -> score.value.toDouble()
        is Score.Mate -> if (score.moves > 0) 10_000.0 - score.moves else -10_000.0 - score.moves
    }
}
