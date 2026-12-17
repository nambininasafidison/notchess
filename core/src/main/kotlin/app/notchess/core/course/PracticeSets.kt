package app.notchess.core.course

import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleLibrary
import app.notchess.core.puzzle.PuzzleThemes
import kotlin.math.abs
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
     * notch above their rating), kept inside the world's band.
     */
    fun target(nextPuzzle: Int): Int = nextPuzzle.coerceIn(band)
}

/** Which puzzles each practice stage draws from the pack, matching its title and its world. */
object PracticeSets {
    /** Ratings that fit each world: easy in world 1, hard in world 10. */
    private val bands: Map<Int, IntRange> = mapOf(
        1 to 400..1000,
        2 to 500..1200,
        3 to 700..1500,
        4 to 800..1600,
        5 to 900..1800,
        6 to 1100..2000,
        7 to 1300..2200,
        8 to 1500..2400,
        9 to 1700..2600,
        10 to 1900..3000,
    )

    private val mates = listOf(
        "backRankMate", "smotheredMate", "anastasiaMate", "arabianMate", "bodenMate",
        "doubleBishopMate", "dovetailMate", "hookMate",
    )
    private val endgames = listOf(
        "endgame", "pawnEndgame", "rookEndgame", "bishopEndgame", "knightEndgame", "queenEndgame", "queenRookEndgame",
    )

    /** By stage id: themes for every practice stage that is not authored. */
    private val byStage: Map<String, PracticeSet> = buildMap {
        fun set(id: String, anyOf: List<String>, allOf: List<String> = emptyList(), fallback: List<String>? = null) {
            val band = bands.getValue(id.substring(1, 3).toInt())
            put(id, PracticeSet(anyOf, allOf, band, fallback?.let { PracticeSet(it, band = band) }))
        }
        // World 1: the basics.
        set("w01-05", listOf("hangingPiece"))
        set("w01-08", listOf("mateIn1"))
        set("w01-10", listOf("hangingPiece", "trappedPiece"))
        // World 2: checkmates.
        set("w02-08", listOf("mateIn1"))
        set("w02-10", listOf("mateIn2"))
        // World 3: tactics.
        set("w03-03", listOf("fork"))
        set("w03-05", listOf("pin"))
        set("w03-07", listOf("skewer"))
        set("w03-09", listOf("discoveredAttack", "doubleCheck"))
        set("w03-12", listOf("fork", "pin", "skewer", "discoveredAttack", "capturingDefender", "deflection", "doubleCheck"))
        // World 4: openings.
        set("w04-04", listOf("opening"))
        set("w04-06", listOf("attackingF2F7", "trappedPiece", "mateIn1", "mateIn2", "smotheredMate"), listOf("opening"), fallback = listOf("opening"))
        set("w04-10", listOf("opening"))
        // World 5: endgames.
        set("w05-04", listOf("pawnEndgame"))
        set("w05-07", listOf("rookEndgame"))
        set("w05-09", endgames)
        // World 6: strategy.
        set("w06-04", listOf("quietMove"), listOf("middlegame"), fallback = listOf("quietMove"))
        set("w06-07", listOf("quietMove", "defensiveMove", "clearance"), listOf("advantage"), fallback = listOf("quietMove", "defensiveMove"))
        // World 7: calculation.
        set("w07-03", listOf("long"))
        set("w07-06", listOf("sacrifice", "deflection", "attraction", "interference", "clearance"))
        set("w07-08", listOf("veryLong"))
        // World 8: attack and defence.
        set("w08-04", listOf("kingsideAttack", "queensideAttack", "attackingF2F7", "exposedKing"))
        set("w08-06", listOf("defensiveMove"))
        set("w08-08", mates)
        // World 9: advanced endgames.
        set("w09-04", endgames)
        set("w09-07", listOf("zugzwang", "quietMove", "underPromotion", "veryLong"), listOf("endgame"), fallback = listOf("zugzwang", "underPromotion"))
        // World 10: mastery. Master games when the pack has them, otherwise deep, quiet ideas.
        set("w10-03", listOf("master", "masterVsMaster"), fallback = listOf("sacrifice", "quietMove", "intermezzo", "clearance", "xRayAttack"))
        set("w10-06", listOf("opening", "middlegame"), listOf("long"), fallback = listOf("opening", "middlegame"))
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
    fun band(world: World): IntRange = bands.getValue(world.number)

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
        // In the band first (the set, then its fallback), then at any rating.
        chain.indices.forEach { i -> near(matching[i], chain[i].band)?.let { return it } }
        chain.indices.forEach { i -> near(matching[i], null)?.let { return it } }
        // Everything was seen: the set's own puzzles again, else any.
        return near(all.filter { set.matches(it) }, set.band)
            ?: near(fresh, set.band)
            ?: near(all, null)
    }
}
