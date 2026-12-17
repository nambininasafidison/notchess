package app.notchess.data

/** The daily training reminder, scheduled by the phone. */
interface Reminders {
    /** True if the phone must ask the player before showing notifications. */
    val needsPermission: Boolean

    /** Asks the player for the notification permission; [onResult] tells if it was granted. */
    fun requestPermission(onResult: (Boolean) -> Unit)

    /** Schedules (or cancels) the daily reminder at [hour] o'clock. */
    fun schedule(enabled: Boolean, hour: Int)

    companion object {
        /** No reminder (tests, previews). */
        val NONE: Reminders = object : Reminders {
            override val needsPermission = false
            override fun requestPermission(onResult: (Boolean) -> Unit) = onResult(true)
            override fun schedule(enabled: Boolean, hour: Int) = Unit
        }
    }
}
