package app.notchess.core.online

import app.notchess.core.Move
import app.notchess.core.Side
import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LichessApiTest {
    @Test
    fun pkceChallengeMatchesTheRfcExample() {
        // RFC 7636, appendix B.
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test
    fun pkceVerifiersAndStatesAreRandomAndUrlSafe() {
        val random = SecureRandom()
        val a = Pkce.verifier(random)
        val b = Pkce.verifier(random)
        assertEquals(64, a.length)
        assertNotEquals(a, b)
        assertTrue(a.all { it.isLetterOrDigit() || it in "-._~" })
        val state = Pkce.state(random)
        assertTrue(state.length >= 20 && state.none { it == '=' || it == '+' || it == '/' })
        assertFalse(Pkce.challenge(a).contains('='))
    }

    @Test
    fun redirectSchemeIsOneLichessAccepts() {
        // Lichess refuses a custom scheme without a dot ("exotic redirect_uri scheme not allowed").
        assertTrue('.' in LichessApi.REDIRECT_SCHEME)
        assertTrue(LichessApi.REDIRECT_SCHEME.all { it.isLowerCase() || it.isDigit() || it in ".+-" })
        assertEquals("${LichessApi.REDIRECT_SCHEME}://${LichessApi.REDIRECT_HOST}", LichessApi.REDIRECT_URI)
    }

    @Test
    fun buildsTheAuthorizeUrlAndReadsTheRedirect() {
        val url = LichessApi.authorizeUrl("E9Mel-ho_a2", "st4te")
        assertEquals(
            "https://lichess.org/oauth?response_type=code&client_id=notchess&redirect_uri=io.github.nambininasafidison.notchess%3A%2F%2Foauth" +
                "&code_challenge_method=S256&code_challenge=E9Mel-ho_a2&scope=board%3Aplay&state=st4te",
            url,
        )
        val ok = OAuthRedirect.parse("io.github.nambininasafidison.notchess://oauth?code=liu_abc%2B1&state=st4te")
        assertEquals("liu_abc+1", ok.code)
        assertEquals("st4te", ok.state)
        assertNull(ok.error)
        val denied = OAuthRedirect.parse("io.github.nambininasafidison.notchess://oauth?error=access_denied&error_description=user+cancelled&state=st4te")
        assertEquals("access_denied", denied.error)
        assertNull(denied.code)
        assertEquals(
            mapOf(
                "grant_type" to "authorization_code",
                "code" to "c",
                "code_verifier" to "v",
                "redirect_uri" to "io.github.nambininasafidison.notchess://oauth",
                "client_id" to "notchess",
            ),
            LichessApi.tokenForm("c", "v"),
        )
    }

    @Test
    fun readsTokenAndAccount() {
        assertEquals("lio_XyZ", LichessApi.parseToken("""{"token_type":"Bearer","access_token":"lio_XyZ","expires_in":31536000}"""))
        assertNull(LichessApi.parseToken("""{"error":"invalid_grant","error_description":"hash mismatch"}"""))
        assertEquals("Georges", LichessApi.parseUsername("""{"id":"georges","username":"Georges","perfs":{"blitz":{"rating":1500}}}"""))
    }

    @Test
    fun readsTheEventStream() {
        val start = LichessApi.parseEvent(
            """{"type":"gameStart","game":{"gameId":"rCRw1AuO","fullId":"rCRw1AuOvonq","color":"black","fen":"rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1","hasMoved":false,"isMyTurn":false,"lastMove":"","opponent":{"id":"philippe","rating":1790,"username":"Philippe"},"perf":"rapid","rated":true,"secondsLeft":600,"source":"lobby","status":{"id":20,"name":"started"},"speed":"rapid","variant":{"key":"standard","name":"Standard"},"compat":{"bot":false,"board":true},"id":"rCRw1AuO"}}""",
        )
        assertEquals(LichessEvent.GameStart("rCRw1AuO", Side.BLACK, "Philippe", boardCompatible = true), start)
        val finish = LichessApi.parseEvent("""{"type":"gameFinish","game":{"gameId":"rCRw1AuO","color":"black","status":{"id":31,"name":"resign"},"winner":"white","compat":{"bot":false,"board":true}}}""")
        assertEquals(LichessEvent.GameFinish("rCRw1AuO"), finish)
        assertIs<LichessEvent.Other>(LichessApi.parseEvent("""{"type":"challenge","challenge":{"id":"x"}}"""))
        // Keep-alive lines and garbage are skipped.
        assertNull(LichessApi.parseEvent(""))
        assertNull(LichessApi.parseEvent("   "))
        assertNull(LichessApi.parseEvent("<html>"))
    }

    @Test
    fun readsTheGameStream() {
        val full = LichessApi.parseBoardEvent(
            """{"type":"gameFull","id":"5IrD6Gzz","variant":{"key":"standard","name":"Standard","short":"Std"},"speed":"rapid","perf":{"name":"Rapid"},"rated":true,"createdAt":1523825103562,"white":{"id":"lovlas","name":"Lovlas","provisional":false,"rating":2500,"title":"IM"},"black":{"id":"leela","name":"leela","rating":2390,"title":null},"initialFen":"startpos","clock":{"initial":900000,"increment":10000},"state":{"type":"gameState","moves":"e2e4 c7c5 f2f4","wtime":898000,"btime":895220,"winc":10000,"binc":10000,"wdraw":false,"bdraw":true,"status":"started"}}""",
        )
        assertIs<BoardEvent.Full>(full)
        val game = full.game
        assertEquals("5IrD6Gzz", game.id)
        assertEquals("Lovlas", game.white.name)
        assertEquals("IM", game.white.title)
        assertNull(game.black.title)
        assertEquals(2390, game.black.rating)
        assertNull(game.initialFen)
        assertEquals(TimeControl(15, 10), game.timeControl)
        assertEquals(listOf("e2e4", "c7c5", "f2f4"), game.state.moves)
        assertEquals(898000L, game.state.whiteMs)
        assertTrue(game.state.blackOffersDraw)
        assertEquals(GameStatus.STARTED, game.state.status)
        assertEquals(Side.WHITE, game.sideOf("LOVLAS"))
        assertEquals(Side.BLACK, game.sideOf("leela"))
        assertNull(game.sideOf("someone"))

        val state = LichessApi.parseBoardEvent("""{"type":"gameState","moves":"e2e4 c7c5 f2f4 d7d6","wtime":7598040,"btime":8395220,"winc":10000,"binc":10000,"status":"resign","winner":"white"}""")
        assertIs<BoardEvent.State>(state)
        assertEquals(GameStatus.RESIGN, state.state.status)
        assertEquals(Side.WHITE, state.state.winner)
        assertTrue(state.state.status.isOver)
        val asked = LichessApi.parseBoardEvent("""{"type":"gameState","moves":"e2e4 c7c5","wtime":1,"btime":1,"status":"started","wdraw":false,"bdraw":true,"wtakeback":false,"btakeback":true}""") as BoardEvent.State
        assertTrue(asked.state.offersDraw(Side.BLACK) && asked.state.asksTakeback(Side.BLACK))
        assertFalse(asked.state.offersDraw(Side.WHITE) || asked.state.asksTakeback(Side.WHITE))

        assertEquals(BoardEvent.OpponentGone(true, 8), LichessApi.parseBoardEvent("""{"type":"opponentGone","gone":true,"claimWinInSeconds":8}"""))
        assertEquals(BoardEvent.Chat("thibault", "Good game!"), LichessApi.parseBoardEvent("""{"type":"chatLine","username":"thibault","text":"Good game!","room":"player"}"""))
        assertNull(LichessApi.parseBoardEvent(""))
    }

    @Test
    fun readsComputerOpponentsAndUnknownStatuses() {
        val full = LichessApi.parseBoardEvent(
            """{"type":"gameFull","id":"g1","rated":false,"white":{"id":"me","name":"Me","rating":1500},"black":{"aiLevel":3},"initialFen":"startpos","state":{"type":"gameState","moves":"","wtime":600000,"btime":600000,"status":"somethingNew"}}""",
        ) as BoardEvent.Full
        assertEquals("Stockfish 3", full.game.black.name)
        assertTrue(full.game.black.isAi)
        assertFalse(full.game.white.isAi)
        assertEquals(GameStatus.UNKNOWN_FINISH, full.game.state.status)
        assertTrue(full.game.state.moves.isEmpty())
    }

    @Test
    fun timeControlsAreRapidOrClassical() {
        assertTrue(TimeControl.BOARD_CHOICES.all { it.speed == Speed.RAPID || it.speed == Speed.CLASSICAL })
        assertEquals(Speed.RAPID, TimeControl(10, 0).speed)
        assertEquals(Speed.CLASSICAL, TimeControl(30, 0).speed)
        assertEquals(Speed.BLITZ, TimeControl(5, 3).speed)
        assertEquals(TimeControl(15, 10), TimeControl.parse("15+10"))
        assertNull(TimeControl.parse("blitz"))
        assertEquals(
            mapOf("rated" to "true", "time" to "15", "increment" to "10", "variant" to "standard", "color" to "random"),
            LichessApi.seekForm(TimeControl(15, 10), rated = true),
        )
        assertEquals("https://lichess.org/api/board/game/abc/move/e7e8q", LichessApi.moveUrl("abc", Move.fromUci("e7e8q").uci))
        assertEquals("https://lichess.org/api/board/game/abc/draw/yes", LichessApi.drawUrl("abc", true))
    }
}
