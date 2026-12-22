package app.notchess.data

import app.notchess.core.update.AppRelease

/** The player's word on notifications, which the phone keeps. */
interface NotificationAccess {
    /** False where there are none (tests, previews): the app then never proposes them. */
    val isAvailable: Boolean

    /** Whether the phone shows the app's notifications. */
    val isAllowed: Boolean

    /** Asks the player, on phones that want it asked; [onResult] tells whether notifications are allowed. */
    fun request(onResult: (Boolean) -> Unit)

    /** Opens the phone's own settings, where notifications refused for good can be allowed again. */
    fun openSettings()

    companion object {
        val NONE: NotificationAccess = object : NotificationAccess {
            override val isAvailable = false
            override val isAllowed = true
            override fun request(onResult: (Boolean) -> Unit) = onResult(true)
            override fun openSettings() = Unit
        }
    }
}

/** Tells the player about a new version while the app is closed. */
interface UpdateNotices {
    /** Whether the phone shows the app's notifications. */
    val isAllowed: Boolean

    /** The app is on screen: it brings the new version up itself. */
    val isAppOpen: Boolean

    /** Has the phone call [UpdateRepository.checkInBackground] a few times a day, or stops it. */
    fun schedule(enabled: Boolean)

    /** Shows the notification for [release], in place of an earlier version's; without a sound if [quiet]. */
    fun post(release: AppRelease, quiet: Boolean)

    /** Takes the notification away: the player has seen the new version, or has it. */
    fun cancel()

    companion object {
        val NONE: UpdateNotices = object : UpdateNotices {
            override val isAllowed = false
            override val isAppOpen = true
            override fun schedule(enabled: Boolean) = Unit
            override fun post(release: AppRelease, quiet: Boolean) = Unit
            override fun cancel() = Unit
        }
    }
}
