package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.engine.SearchLimits
import kotlin.math.exp
import kotlin.random.Random

/**
 * Réglages du moteur pour une force donnée.
 *
 * Au-delà de 3190 Elo, plus de limite : c'est Stockfish à pleine puissance.
 * Au-dessus de 1320 Elo, Stockfish sait se limiter lui-même (UCI_LimitStrength / UCI_Elo).
 * En dessous, on réduit la profondeur et on tire au sort parmi plusieurs coups (MultiPV),
 * en favorisant les meilleurs : le moteur fait alors des fautes humaines, y compris
 * laisser une pièce en prise aux plus bas niveaux.
 */
data class EngineSettings(
    val targetElo: Int,
    val limitStrength: Boolean,
    val uciElo: Int?,
    val depth: Int?,
    val moveTimeMs: Int,
    val multiPv: Int,
    /** Tolérance du tirage en centipions : 0 = toujours le meilleur coup. */
    val samplingTemperatureCp: Double,
) {
    /** Options UCI à régler pendant la recherche de l'adversaire. */
    fun options(): Map<String, String> = buildMap {
        put("Skill Level", "20")
        put("UCI_LimitStrength", limitStrength.toString())
        if (uciElo != null) put("UCI_Elo", uciElo.toString())
        put("MultiPV", multiPv.toString())
    }

    /** Limites de la recherche de l'adversaire. */
    fun limits(): SearchLimits = SearchLimits(depth = depth, moveTimeMs = moveTimeMs)

    companion object {
        const val STOCKFISH_MIN_ELO = 1320
        const val STOCKFISH_MAX_ELO = 3190

        /** Vrai si cette force dépasse ce que Stockfish sait simuler : il joue alors sans limite. */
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
            // 200 Elo → profondeur 1, 10 coups candidats, tirage très large ;
            // 1320 Elo → profondeur 8, 4 candidats, tirage serré.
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

        /** Options pour l'analyse du coach : pleine force, [multiPv] variantes. */
        fun analysis(multiPv: Int = 1): Map<String, String> = mapOf(
            "Skill Level" to "20",
            "UCI_LimitStrength" to "false",
            "MultiPV" to multiPv.toString(),
        )
    }
}

/** Un coup candidat proposé par le moteur, avec son évaluation (point de vue du camp au trait). */
data class Candidate(val move: Move, val score: Score)

/** L'adversaire adaptatif : toujours un peu plus fort que le joueur, pour le tirer vers le haut. */
object AdaptiveOpponent {
    /** Écart visé au-dessus du classement du joueur. */
    const val STRETCH = 75

    /** Ce que chaque victoire d'affilée ajoute à l'écart. */
    const val STREAK_STEP = 100

    /** Nombre de victoires d'affilée prises en compte (écart maximal : +575). */
    const val MAX_STREAK_STEPS = 5

    /**
     * Elo de l'adversaire : un cran au-dessus du joueur, et un cran de plus à chaque
     * victoire classée d'affilée, pour que le joueur grimpe aussi vite que son jeu.
     */
    fun targetElo(playerElo: Int, winStreak: Int = 0): Int =
        (playerElo + STRETCH + STREAK_STEP * winStreak.coerceIn(0, MAX_STREAK_STEPS)).coerceAtLeast(200)

    fun settingsFor(playerElo: Int, winStreak: Int = 0): EngineSettings =
        EngineSettings.forElo(targetElo(playerElo, winStreak))

    /**
     * Choisit un coup parmi les candidats MultiPV : le meilleur le plus souvent, un
     * coup plus faible parfois, d'autant plus que la température est haute.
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
