package app.notchess.core.puzzle

import kotlin.random.Random

/** A collection of puzzles, sorted by rating, to pick from by level and theme. */
class PuzzleLibrary(puzzles: List<Puzzle>) {
    val puzzles: List<Puzzle> = puzzles.sortedBy { it.rating }

    val size: Int get() = puzzles.size

    /**
     * A puzzle close to [target] that is not in [exclude], optionally with [theme].
     * The rating window widens until something is found; null if nothing matches.
     */
    fun pick(
        target: Int,
        exclude: Set<String> = emptySet(),
        theme: String? = null,
        random: Random = Random.Default,
    ): Puzzle? {
        val pool = if (theme == null) puzzles else puzzles.filter { theme in it.themes }
        if (pool.isEmpty()) return null
        var window = 50
        while (window <= 3_000) {
            val candidates = pool.filter { it.id !in exclude && kotlin.math.abs(it.rating - target) <= window }
            if (candidates.isNotEmpty()) return candidates[random.nextInt(candidates.size)]
            window *= 2
        }
        return pool.filter { it.id !in exclude }.randomOrNull(random)
    }

    fun themes(): Set<String> = puzzles.flatMapTo(HashSet()) { it.themes }

    /** How many puzzles of the pack have each theme. */
    val themeCounts: Map<String, Int> by lazy {
        val counts = HashMap<String, Int>()
        for (puzzle in puzzles) for (theme in puzzle.themes) counts[theme] = (counts[theme] ?: 0) + 1
        counts
    }

    companion object {
        /** Reads a pack: one puzzle per line, see [Puzzle.parse]. */
        fun parse(lines: Sequence<String>): PuzzleLibrary = PuzzleLibrary(lines.mapNotNull(Puzzle::parse).toList())
    }
}
