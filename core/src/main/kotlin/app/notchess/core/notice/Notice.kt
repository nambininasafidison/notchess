package app.notchess.core.notice

import app.notchess.core.LocalizedText

/** The kinds of notification: the player turns each on or off by itself. */
enum class NoticeKind(val key: String) {
    /** The day's training, at the hour the player chose. */
    DAILY("daily"),

    /** The streak of days would end tonight. */
    STREAK("streak"),

    /** Positions of the player's games are due again. */
    REVIEWS("reviews"),

    /** A goal within reach, a rematch, an invitation to come back. */
    GOALS("goals"),

    /** What the week came to, on Sundays. */
    WEEK("week"),
}

/** The moments of the day the app may speak up. */
enum class NoticeSlot {
    /** Away from the player's hour: at noon, or at six for those who train at midday. */
    SPARE,

    /** The hour the player chose. */
    MAIN,

    /** The last call for the streak. */
    EVENING,
}

/** The screen a notification opens. */
enum class NoticeTarget(val key: String) {
    JOURNEY("journey"), PLAY("play"), TACTICS("tactics"), REVIEWS("reviews"), HISTORY("history"), COACH("coach");

    companion object {
        fun fromKey(key: String?): NoticeTarget? = entries.firstOrNull { it.key == key }
    }
}

/** What the picture of a notification shows. */
enum class NoticePicture { JOURNEY, PUZZLES, GAME, STREAK, REVIEWS, SUMMIT, BOSS, HISTORY, WEEK, WELCOME_BACK }

/** One notification, ready to be shown. */
data class Notice(
    val kind: NoticeKind,
    val title: LocalizedText,
    val text: LocalizedText,
    /** The words of its button. */
    val action: LocalizedText,
    val target: NoticeTarget,
    val picture: NoticePicture,
)

/** What was already sent, so that the app never insists. */
data class NoticeLog(
    /** The last day something was sent (days since 1970-01-01), and how many that day. */
    val day: Long = 0,
    val count: Int = 0,
    /** The last day a goal was sent. */
    val goalDay: Long = 0,
    /** What the last one showed: the next one shows something else. */
    val picture: NoticePicture? = null,
) {
    fun after(notice: Notice, today: Long): NoticeLog = NoticeLog(
        day = today,
        count = if (day == today) count + 1 else 1,
        goalDay = if (notice.kind == NoticeKind.GOALS) today else goalDay,
        picture = notice.picture,
    )

    fun encode(): String = "$day,$count,$goalDay,${picture?.name.orEmpty()}"

    companion object {
        fun decode(text: String?): NoticeLog = runCatching {
            val n = text!!.split(',')
            NoticeLog(n[0].toLong(), n[1].toInt(), n[2].toLong(), NoticePicture.entries.firstOrNull { it.name == n.getOrNull(3) })
        }.getOrDefault(NoticeLog())
    }
}
