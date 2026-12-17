package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.engine.SearchLimits
import kotlin.math.exp
import kotlin.random.Random

/**
 * Engine settings for a given strength.
 *
 * Above 3190 Elo there is no limit: Stockfish plays at full strength.
 * From 1320 Elo, Stockfish can limit itself (UCI_LimitStrength / UCI_Elo).
 * Below that, we reduce the depth and pick at random among several moves (MultiPV),
 * favoring the best ones: the engine then makes human-like mistakes, including
 * leaving a piece hanging at the lowest levels.
 */
data class EngineSettings(
    val targetElo: Int,
    val limitStrength: Boolean,
    val uciElo: Int?,
    val depth: Int?,
    val moveTimeMs: Int,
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

    /** Limits of the opponent's search. */
    fun limits(): SearchLimits = SearchLimits(depth = depth, moveTimeMs = moveTimeMs)

    companion object {
        const val STOCKFISH_MIN_ELO = 1320
        const val STOCKFISH_MAX_ELO = 3190

        /** True if this strength exceeds what Stockfish can emulate: it then plays without limit. */
        fun isFullStrength(elo: Int): Boolean = elo > STOCKFISH_MAX_ELO

        fun forElo(elo: Int): EngineSettings {
            if (isFullStrength(elo)) {
                return EngineSettings(
                    targetElo = elo,
                    limitStrength = false,
                    uciElo = null,
                    depth = null,
                    moveTimeMs = 1_500,
                    multiPv = 1,
                    samplingTemperatureCp = 0.0,
                )
            }
            val target = elo.coerceAtLeast(200)
            if (target >= STOCKFISH_MIN_ELO) {
                return EngineSettings(
                    targetElo = target,
                    limitStrength = true,
                    uciElo = target,
                    depth = null,
                    moveTimeMs = if (target < 2000) 400 else 700,
                    multiPv = 1,
                    samplingTemperatureCp = 0.0,
                )
            }
            // 200 Elo → depth 1, 10 candidate moves, very wide sampling;
            // 1320 Elo → depth 8, 4 candidates, tight sampling.
            val t = (target - 200) / (STOCKFISH_MIN_ELO - 200).toDouble()
            return EngineSettings(
                targetElo = target,
                limitStrength = false,
                uciElo = null,
                depth = 1 + Math.round(t * 7).toInt(),
                moveTimeMs = 300,
                multiPv = Math.round(10 - 6 * t).toInt(),
                samplingTemperatureCp = 260.0 - 210.0 * t,
            )
        }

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
     * (but still above) while the player is struggling.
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
