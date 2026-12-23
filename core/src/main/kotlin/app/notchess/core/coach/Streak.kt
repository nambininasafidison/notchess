package app.notchess.core.coach

/** The days in a row the player has trained. */
object Streak {
    /**
     * The days in a row up to [today]; a day not played yet does not break it, so it
     * counts up to yesterday until the player trains. [days] in any order.
     */
    fun length(days: List<DayActivity>, today: Long): Int {
        val active = days.filter { it.isActive }.mapTo(HashSet()) { it.day }
        var day = if (today in active) today else today - 1
        var length = 0
        while (day in active) {
            length++
            day--
        }
        return length
    }

    /** The last seven days, the oldest first: each day and whether the player trained. */
    fun week(days: List<DayActivity>, today: Long): List<Pair<Long, Boolean>> {
        val active = days.filter { it.isActive }.mapTo(HashSet()) { it.day }
        return (today - 6..today).map { it to (it in active) }
    }
}
