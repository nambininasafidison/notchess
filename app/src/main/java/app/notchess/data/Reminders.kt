package app.notchess.data

/** The daily training reminder, scheduled by the phone. */
fun interface Reminders {
    /** Schedules (or cancels) the daily reminder at [hour] o'clock. */
    fun schedule(enabled: Boolean, hour: Int)

    companion object {
        /** No reminder (tests, previews). */
        val NONE = Reminders { _, _ -> }
    }
}
