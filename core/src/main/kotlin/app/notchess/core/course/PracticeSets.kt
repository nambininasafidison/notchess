package app.notchess.core.course

import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleLibrary
import app.notchess.core.puzzle.PuzzleThemes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The puzzles of a practice stage: those with at least one of [anyOf] and all of
 * [allOf] (Lichess theme names), rated within [band]. If the pack has none, the
 * [fallback] set is used instead.
 */
data class PracticeSet(
    val anyOf: List<String>,
    val allOf: List<String> = emptyList(),
    val band: IntRange,
    val fallback: PracticeSet? = null,
) {
    fun matches(puzzle: Puzzle): Boolean =
        (anyOf.isEmpty() || anyOf.any { it in puzzle.themes }) && allOf.all { it in puzzle.themes }

    /** Every theme named by the set and its fallback. */
    val themes: Set<String> get() = (anyOf + allOf).toSet() + fallback?.themes.orEmpty()

    /**
     * The rating to aim at: the player's next puzzle level ([nextPuzzle], already a
     * notch above their rating), never below the world's band, and above it, up to
     * [ABOVE_BAND] higher, for a player stronger than the world: the world hardens with
     * the player.
     */
    fun target(nextPuzzle: Int): Int = nextPuzzle.coerceIn(band.first, band.last + ABOVE_BAND)

    /**
     * The rating of a world's test: in the lower third of the band, whatever the
     * player's level, so passing it says the world's themes are held at the world's level.
     */
    val testTarget: Int get() = band.first + (band.last - band.first) / 3

    companion object {
        /** How far above its band a world follows a stronger player. */
        const val ABOVE_BAND = 300
    }
}

/** Which puzzles each practice stage draws from the pack, matching its title and its world. */
object PracticeSets {
    /**
     * Ratings that fit each world (Lichess puzzle ratings): easy in world 1, the hardest
     * puzzles of the pack in world 20, on the journey's curve ([Curriculum.climb]).
     */
    fun band(world: Int): IntRange {
        val low = (FIRST_BAND + (LAST_BAND - FIRST_BAND) * Curriculum.climb(world)).roundToInt()
        return low..minOf(MAX_PUZZLE, low + BAND_WIDTH)
    }

    /** The lowest rating of world 1's band, and of the last world's. */
    private const val FIRST_BAND = 500
    private const val LAST_BAND = 2970

    /** The spread of ratings in a band. */
    private const val BAND_WIDTH = 600

    /** The hardest puzzles the pack keeps. */
    const val MAX_PUZZLE = 3100

    private val mates = listOf(
        "backRankMate", "smotheredMate", "anastasiaMate", "arabianMate", "bodenMate",
        "doubleBishopMate", "dovetailMate", "hookMate",
    )
    private val endgames = listOf(
        "endgame", "pawnEndgame", "rookEndgame", "bishopEndgame", "knightEndgame", "queenEndgame", "queenRookEndgame",
    )
    private val motifs = listOf(
        "fork", "pin", "skewer", "discoveredAttack", "doubleCheck", "capturingDefender", "deflection", "attraction",
        "clearance", "interference", "intermezzo", "xRayAttack", "sacrifice", "quietMove", "defensiveMove", "zugzwang",
    )

    /** By stage id: themes for every practice stage that is not authored. */
    private val byStage: Map<String, PracticeSet> = buildMap {
        fun set(id: String, anyOf: List<String>, allOf: List<String> = emptyList(), fallback: List<String>? = null) {
            val band = band(id.substring(1, 3).toInt())
            put(id, PracticeSet(anyOf, allOf, band, fallback?.let { PracticeSet(it, band = band) }))
        }
        // World 1: the basics.
        set("w01-05", listOf("hangingPiece"))
        set("w01-08", listOf("mateIn1"))
        set("w01-10", listOf("hangingPiece", "trappedPiece"))
        set("w01-13", listOf("defensiveMove", "hangingPiece"))
        // World 2: checkmates.
        set("w02-08", listOf("mateIn1"))
        set("w02-10", listOf("mateIn2"))
        set("w02-13", listOf("mateIn3"))
        // World 3: tactics.
        set("w03-03", listOf("fork"))
        set("w03-05", listOf("pin"))
        set("w03-07", listOf("skewer"))
        set("w03-09", listOf("discoveredAttack", "doubleCheck"))
        set("w03-12", listOf("fork", "pin", "skewer", "discoveredAttack", "capturingDefender", "deflection", "doubleCheck"))
        set("w03-15", listOf("trappedPiece"))
        // World 4: openings.
        set("w04-04", listOf("opening"))
        set("w04-06", listOf("attackingF2F7", "trappedPiece", "mateIn1", "mateIn2", "smotheredMate"), listOf("opening"), fallback = listOf("opening"))
        set("w04-10", listOf("opening"))
        set("w04-13", listOf("hangingPiece", "fork", "pin", "trappedPiece"), listOf("opening"), fallback = listOf("opening"))
        // World 5: endgames.
        set("w05-04", listOf("pawnEndgame"))
        set("w05-07", listOf("rookEndgame"))
        set("w05-09", endgames)
        set("w05-12", listOf("bishopEndgame", "knightEndgame"), fallback = endgames)
        // World 6: strategy.
        set("w06-04", listOf("quietMove"), listOf("middlegame"), fallback = listOf("quietMove"))
        set("w06-07", listOf("quietMove", "defensiveMove", "clearance"), listOf("advantage"), fallback = listOf("quietMove", "defensiveMove"))
        set("w06-11", listOf("quietMove"))
        // World 7: calculation.
        set("w07-03", listOf("long"))
        set("w07-06", listOf("sacrifice", "deflection", "attraction", "interference", "clearance"))
        set("w07-08", listOf("veryLong"))
        set("w07-11", listOf("mateIn3", "mateIn4"))
        // World 8: attack and defence.
        set("w08-04", listOf("kingsideAttack", "queensideAttack", "attackingF2F7", "exposedKing"))
        set("w08-06", listOf("defensiveMove"))
        set("w08-08", mates)
        set("w08-11", listOf("sacrifice"), listOf("kingsideAttack"), fallback = listOf("sacrifice", "exposedKing"))
        // World 9: advanced endgames.
        set("w09-04", endgames)
        set("w09-07", listOf("zugzwang", "quietMove", "underPromotion", "veryLong"), listOf("endgame"), fallback = listOf("zugzwang", "underPromotion"))
        set("w09-10", listOf("queenEndgame", "queenRookEndgame"), fallback = endgames)
        // World 10: the complete player. Titled players' games when the pack has them, otherwise deep, quiet ideas.
        set("w10-03", listOf("master", "masterVsMaster"), fallback = listOf("sacrifice", "quietMove", "intermezzo", "clearance", "xRayAttack"))
        set("w10-06", listOf("opening", "middlegame"), listOf("long"), fallback = listOf("opening", "middlegame"))
        set("w10-09", motifs)
        // World 11: tactical vision.
        set("w11-02", listOf("intermezzo"))
        set("w11-04", listOf("xRayAttack"), fallback = listOf("skewer", "xRayAttack"))
        set("w11-05", listOf("clearance", "interference"))
        set("w11-06", listOf("intermezzo", "xRayAttack", "clearance", "interference", "deflection", "attraction", "quietMove"))
        // World 12: defense.
        set("w12-02", listOf("defensiveMove"))
        set("w12-04", listOf("equality"), fallback = listOf("defensiveMove"))
        set("w12-05", listOf("defensiveMove", "equality", "quietMove"))
        // World 13: positional play.
        set("w13-02", listOf("quietMove"), listOf("advantage"), fallback = listOf("quietMove"))
        set("w13-04", listOf("middlegame"), listOf("quietMove"), fallback = listOf("middlegame"))
        set("w13-05", listOf("quietMove", "defensiveMove", "clearance", "zugzwang"))
        // World 14: master endgames.
        set("w14-02", listOf("rookEndgame"))
        set("w14-04", listOf("bishopEndgame", "knightEndgame"), fallback = endgames)
        set("w14-05", listOf("queenEndgame", "queenRookEndgame", "rookEndgame"))
        // World 15: opening mastery.
        set("w15-02", listOf("opening"))
        set("w15-04", listOf("attackingF2F7", "kingsideAttack", "exposedKing"), listOf("opening"), fallback = listOf("opening"))
        set("w15-05", listOf("opening"))
        // World 16: deep calculation.
        set("w16-02", listOf("long"))
        set("w16-04", listOf("mateIn4", "mateIn5", "mateIn3"))
        set("w16-05", listOf("veryLong"))
        // World 17: sacrifices.
        set("w17-02", listOf("sacrifice"))
        set("w17-04", listOf("attraction", "deflection"))
        set("w17-05", listOf("sacrifice", "attraction", "deflection", "clearance", "interference", "xRayAttack"))
        // World 18: against the machine.
        set("w18-02", listOf("crushing"))
        set("w18-04", listOf("equality", "defensiveMove"))
        set("w18-05", motifs)
        // World 19: grandmaster.
        set("w19-02", listOf("master", "masterVsMaster"), fallback = listOf("sacrifice", "quietMove", "intermezzo"))
        set("w19-04", motifs)
        set("w19-05", motifs + endgames)
        // World 20: the engine.
        set("w20-02", motifs)
        set("w20-03", endgames)
        set("w20-04", emptyList())
    }

    /**
     * Tags of the pack that are neither motifs nor phases (see tools/build_puzzles.py):
     * length and evaluation; "master" and "masterVsMaster" (master games) are used when
     * the pack keeps them.
     */
    val packTags: Set<String> = setOf(
        "short", "long", "veryLong", "oneMove", "crushing", "advantage", "equality", "mate", "master", "masterVsMaster",
    )

    /** Every theme name the app knows. */
    val knownThemes: Set<String> get() = PuzzleThemes.motifs.keys + PuzzleThemes.phases.keys + packTags

    /** The set of a practice stage drawn from the pack; null for lessons and authored practice. */
    fun forStage(stageId: String): PracticeSet? = byStage[stageId]

    /** The world's rating band. */
    fun band(world: World): IntRange = band(world.number)

    /**
     * The world's themes (those of its practice sets), to complete a review set when
     * the player has too few mistakes of their own.
     */
    fun forWorld(world: World): PracticeSet {
        val sets = world.stages.mapNotNull { byStage[it.id] }
        val themes = sets.flatMap { it.anyOf }.distinct()
        val fallback = sets.mapNotNull { it.fallback }.flatMap { it.anyOf }.distinct()
        return PracticeSet(
            anyOf = themes,
            band = band(world),
            fallback = PracticeSet(fallback.ifEmpty { themes }, band = band(world)),
        )
    }

    /**
     * A puzzle of [set] close to [target], not in [exclude]. It looks in the band first,
     * then at any rating, then in the fallback set, then anywhere: a set always gets a
     * puzzle as long as the pack has one.
     */
    fun pick(library: PuzzleLibrary, set: PracticeSet, target: Int, exclude: Set<String> = emptySet(), random: Random = Random.Default): Puzzle? {
        val all = library.puzzles
        val fresh = all.filter { it.id !in exclude }
        fun near(pool: List<Puzzle>, range: IntRange?): Puzzle? {
            val inRange = if (range == null) pool else pool.filter { it.rating in range }
            if (inRange.isEmpty()) return null
            var window = 50
            while (window <= 3_200) {
                val candidates = inRange.filter { abs(it.rating - target) <= window }
                if (candidates.isNotEmpty()) return candidates[random.nextInt(candidates.size)]
                window *= 2
            }
            return inRange[random.nextInt(inRange.size)]
        }
        val chain = generateSequence(set) { it.fallback }.toList()
        val matching = chain.map { s -> fresh.filter { s.matches(it) } }
        // In the band first (the set, then its fallback; widened above for a stronger player), then at any rating.
        fun widened(band: IntRange) = band.first..maxOf(band.last, target + 100)
        chain.indices.forEach { i -> near(matching[i], widened(chain[i].band))?.let { return it } }
        chain.indices.forEach { i -> near(matching[i], null)?.let { return it } }
        // Everything was seen: the set's own puzzles again, else any.
        return near(all.filter { set.matches(it) }, set.band)
            ?: near(fresh, set.band)
            ?: near(all, null)
    }
}
