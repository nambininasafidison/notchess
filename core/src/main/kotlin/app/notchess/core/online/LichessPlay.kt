package app.notchess.core.online

import java.net.URLEncoder

/** Who the player meets on Lichess. */
enum class OnlineOpponent(val key: String) {
    /** A random player, found by a seek. */
    ANYONE("anyone"),

    /** A player chosen by name, sent a challenge. */
    FRIEND("friend"),

    /** Lichess's own computer opponent. */
    AI("ai");

    companion object {
        fun fromKey(key: String?): OnlineOpponent = entries.firstOrNull { it.key == key } ?: ANYONE
    }
}

/** How a game starts. */
enum class PlayWay {
    /** A seek from Notchess, played here with the Board API. */
    SEEK,

    /** A challenge from Notchess, played here when the friend accepts. */
    CHALLENGE,

    /** A game against the Lichess AI, played here. */
    AI,

    /** Lichess itself, on its site or app: the game comes back to the history once played. */
    ON_LICHESS,
}

/**
 * Lichess's rules for third-party apps like Notchess (https://lichess.org/api, Board API):
 * rapid and classical games against anyone; blitz too against a friend or the Lichess AI;
 * everything else is played on Lichess itself. Notchess never works around them.
 */
object LichessPlay {
    /** Strength of the Lichess AI. */
    val AI_LEVELS = 1..8

    /** The quick pairings of the Lichess lobby, which a link can join at once. */
    private val POOLS = setOf("1+0", "2+1", "3+0", "3+2", "5+0", "5+3", "10+0", "10+5", "15+10", "30+0", "30+20")

    /** How a game at [clock] against [opponent] is played. */
    fun way(clock: TimeControl, opponent: OnlineOpponent): PlayWay = when {
        clock.speed == Speed.BULLET -> PlayWay.ON_LICHESS
        clock.speed == Speed.BLITZ && opponent == OnlineOpponent.ANYONE -> PlayWay.ON_LICHESS
        opponent == OnlineOpponent.ANYONE -> PlayWay.SEEK
        opponent == OnlineOpponent.FRIEND -> PlayWay.CHALLENGE
        else -> PlayWay.AI
    }

    /**
     * The Lichess page that starts the game: the lobby's quick pairing for its clocks, or the
     * game form, filled in (the friend's name, the AI) for the player to confirm.
     */
    fun webUrl(clock: TimeControl, opponent: OnlineOpponent, friend: String? = null): String {
        val form = "time=realTime&minutesPerSide=${clock.minutes}&increment=${clock.increment}"
        return when (opponent) {
            OnlineOpponent.ANYONE -> if (clock.label in POOLS) "${LichessApi.BASE}/#pool/${clock.label}" else "${LichessApi.BASE}/?$form#hook"
            OnlineOpponent.FRIEND -> {
                val user = friend?.trim()?.takeIf { it.isNotEmpty() }?.let { "user=${URLEncoder.encode(it, "UTF-8")}&" }.orEmpty()
                "${LichessApi.BASE}/?$user$form#friend"
            }
            OnlineOpponent.AI -> "${LichessApi.BASE}/?$form#ai"
        }
    }

    /** A challenge to [username], kept open while the connection is ([LichessApi.challengeUrl]). */
    fun challengeForm(clock: TimeControl, rated: Boolean): Map<String, String> = linkedMapOf(
        "rated" to rated.toString(),
        "clock.limit" to (clock.minutes * 60).toString(),
        "clock.increment" to clock.increment.toString(),
        "color" to "random",
        "variant" to "standard",
        "keepAliveStream" to "true",
    )

    /** A game against the Lichess AI at [level] (always casual). */
    fun aiForm(clock: TimeControl, level: Int): Map<String, String> = linkedMapOf(
        "level" to level.coerceIn(AI_LEVELS).toString(),
        "clock.limit" to (clock.minutes * 60).toString(),
        "clock.increment" to clock.increment.toString(),
        "color" to "random",
        "variant" to "standard",
    )

    /** The game or challenge id in Lichess's answer. */
    fun parseId(json: String): String? {
        val obj = Json.parseObject(json) ?: return null
        return (obj.string("id") ?: obj.obj("challenge")?.string("id"))?.takeIf { it.isNotBlank() }
    }

    /** How a challenge ended, from the last line of its stream ("accepted", "declined"…); null for the other lines. */
    fun parseDone(line: String): String? = Json.parseObject(line)?.string("done")
}
