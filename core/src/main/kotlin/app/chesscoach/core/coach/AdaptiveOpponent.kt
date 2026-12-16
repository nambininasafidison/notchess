package app.chesscoach.core.coach

import app.chesscoach.core.Move
import kotlin.math.exp
import kotlin.random.Random

/**
 * Réglages du moteur pour une force donnée.
 *
 * Au-dessus de 1320 Elo, Stockfish sait se limiter lui-même (UCI_LimitStrength / UCI_Elo).
 * En dessous, on combine Skill Level, une profondeur réduite et un tirage parmi les
 * meilleurs coups (MultiPV) pour qu'il fasse des fautes humaines.
 */
data class EngineSettings(
    val targetElo: Int,
    val limitStrength: Boolean,
    val uciElo: Int?,
    val skillLevel: Int,
    val depth: Int?,
    val moveTimeMs: Int,
    val multiPv: Int,
    /** Tolérance du tirage en centipions : 0 = toujours le meilleur coup. */
    val samplingTemperatureCp: Double,
) {
    /** Commandes « setoption » à envoyer avant la recherche. */
    fun uciOptions(): List<String> = buildList {
        add("setoption name Skill Level value $skillLevel")
        add("setoption name UCI_LimitStrength value $limitStrength")
        if (uciElo != null) add("setoption name UCI_Elo value $uciElo")
        add("setoption name MultiPV value $multiPv")
    }

    /** Commande « go » correspondant à ces réglages. */
    fun goCommand(): String = if (depth != null) "go depth $depth movetime $moveTimeMs" else "go movetime $moveTimeMs"

    companion object {
        const val STOCKFISH_MIN_ELO = 1320
        const val STOCKFISH_MAX_ELO = 3190

        fun forElo(elo: Int): EngineSettings {
            val target = elo.coerceIn(200, STOCKFISH_MAX_ELO)
            if (target >= STOCKFISH_MIN_ELO) {
                return EngineSettings(
                    targetElo = target,
                    limitStrength = true,
                    uciElo = target,
                    skillLevel = 20,
                    depth = null,
                    moveTimeMs = if (target < 2000) 400 else 800,
                    multiPv = 1,
                    samplingTemperatureCp = 0.0,
                )
            }
            // 200 → niveau 0, profondeur 1 ; 1320 → niveau 6, profondeur 6.
            val t = (target - 200) / (STOCKFISH_MIN_ELO - 200).toDouble()
            return EngineSettings(
                targetElo = target,
                limitStrength = false,
                uciElo = null,
                skillLevel = (t * 6).toInt().coerceIn(0, 6),
                depth = 1 + (t * 5).toInt(),
                moveTimeMs = 250,
                multiPv = 4,
                samplingTemperatureCp = 220.0 - 180.0 * t,
            )
        }
    }
}

/** Un coup candidat proposé par le moteur, avec son évaluation (point de vue du camp au trait). */
data class Candidate(val move: Move, val score: Score)

/** L'adversaire adaptatif : toujours un peu plus fort que le joueur, pour le tirer vers le haut. */
object AdaptiveOpponent {
    /** Écart visé au-dessus du classement du joueur. */
    const val STRETCH = 75

    fun targetElo(playerElo: Int): Int = (playerElo + STRETCH).coerceAtLeast(200)

    fun settingsFor(playerElo: Int): EngineSettings = EngineSettings.forElo(targetElo(playerElo))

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
