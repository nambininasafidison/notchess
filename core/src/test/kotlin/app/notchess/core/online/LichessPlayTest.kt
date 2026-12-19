package app.notchess.core.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LichessPlayTest {
    private val bullet = TimeControl(1, 0)
    private val blitz = TimeControl(3, 2)
    private val rapid = TimeControl(10, 5)
    private val classical = TimeControl(30, 20)

    @Test
    fun followsLichessRulesForThirdPartyApps() {
        // Rapid and classical: everything is played here.
        for (clock in listOf(rapid, classical)) {
            assertEquals(PlayWay.SEEK, LichessPlay.way(clock, OnlineOpponent.ANYONE))
            assertEquals(PlayWay.CHALLENGE, LichessPlay.way(clock, OnlineOpponent.FRIEND))
            assertEquals(PlayWay.AI, LichessPlay.way(clock, OnlineOpponent.AI))
        }
        // Blitz: a friend or the AI here, anyone on Lichess itself.
        assertEquals(PlayWay.ON_LICHESS, LichessPlay.way(blitz, OnlineOpponent.ANYONE))
        assertEquals(PlayWay.CHALLENGE, LichessPlay.way(blitz, OnlineOpponent.FRIEND))
        assertEquals(PlayWay.AI, LichessPlay.way(blitz, OnlineOpponent.AI))
        // Bullet: always on Lichess.
        for (opponent in OnlineOpponent.entries) assertEquals(PlayWay.ON_LICHESS, LichessPlay.way(bullet, opponent))
        // Every clock offered has a way.
        for (clock in TimeControl.PRESETS.values.flatten()) LichessPlay.way(clock, OnlineOpponent.ANYONE)
    }

    @Test
    fun opensTheRightLichessPage() {
        assertEquals("https://lichess.org/#pool/1+0", LichessPlay.webUrl(bullet, OnlineOpponent.ANYONE))
        assertEquals("https://lichess.org/#pool/3+2", LichessPlay.webUrl(blitz, OnlineOpponent.ANYONE))
        // 1+1 has no quick pairing: the game form, filled in.
        assertEquals(
            "https://lichess.org/?time=realTime&minutesPerSide=1&increment=1#hook",
            LichessPlay.webUrl(TimeControl(1, 1), OnlineOpponent.ANYONE),
        )
        assertEquals(
            "https://lichess.org/?user=Bob_42&time=realTime&minutesPerSide=1&increment=0#friend",
            LichessPlay.webUrl(bullet, OnlineOpponent.FRIEND, " Bob_42 "),
        )
        assertEquals("https://lichess.org/?time=realTime&minutesPerSide=1&increment=0#friend", LichessPlay.webUrl(bullet, OnlineOpponent.FRIEND, ""))
        assertEquals("https://lichess.org/?time=realTime&minutesPerSide=2&increment=1#ai", LichessPlay.webUrl(TimeControl(2, 1), OnlineOpponent.AI))
    }

    @Test
    fun writesChallengesAsTheApiWantsThem() {
        assertEquals("https://lichess.org/api/challenge/Bob_42", LichessApi.challengeUrl(" Bob_42 "))
        assertEquals("https://lichess.org/api/challenge/abcd1234/cancel", LichessApi.cancelChallengeUrl("abcd1234"))
        assertEquals(
            mapOf(
                "rated" to "true",
                "clock.limit" to "180",
                "clock.increment" to "2",
                "color" to "random",
                "variant" to "standard",
                "keepAliveStream" to "true",
            ),
            LichessPlay.challengeForm(blitz, rated = true),
        )
        val ai = LichessPlay.aiForm(rapid, level = 12)
        assertEquals("8", ai["level"])
        assertEquals("600", ai["clock.limit"])
        assertEquals("5", ai["clock.increment"])
    }

    @Test
    fun readsChallengeAnswers() {
        assertEquals("abcd1234", LichessPlay.parseId("""{"id":"abcd1234","url":"https://lichess.org/abcd1234","status":"created"}"""))
        assertEquals("q7ZvsdUF", LichessPlay.parseId("""{"challenge":{"id":"q7ZvsdUF"},"socketVersion":0}"""))
        assertNull(LichessPlay.parseId("""{"done":"declined"}"""))
        assertEquals("declined", LichessPlay.parseDone("""{"done":"declined"}"""))
        assertNull(LichessPlay.parseDone("""{"id":"abcd1234"}"""))
        assertNull(LichessPlay.parseDone(""))
    }

    @Test
    fun asksForTheGamesSinceAVisit() {
        assertEquals(
            "https://lichess.org/api/games/user/Rival_Fan?max=10&moves=true&clocks=false&evals=false&opening=false&since=1700000000000",
            LichessGames.exportUrl("Rival_Fan", 10, since = 1_700_000_000_000),
        )
    }

    @Test
    fun remembersTheOpponentChoice() {
        for (o in OnlineOpponent.entries) assertEquals(o, OnlineOpponent.fromKey(o.key))
        assertEquals(OnlineOpponent.ANYONE, OnlineOpponent.fromKey(null))
    }
}
