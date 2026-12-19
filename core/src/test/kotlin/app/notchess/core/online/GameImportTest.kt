package app.notchess.core.online

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Outcome
import app.notchess.core.Side
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameImportTest {
    private val archives = """
        {"archives":["https://api.chess.com/pub/player/magnus_fan/games/2024/11","https://api.chess.com/pub/player/magnus_fan/games/2024/12"]}
    """.trimIndent()

    /** A monthly archive, as https://api.chess.com/pub/player/{username}/games/{YYYY}/{MM} sends it. */
    private val month = """
        {"games":[
          {"url":"https://www.chess.com/game/live/111","pgn":"[Event \"Live Chess\"]\n[Site \"Chess.com\"]\n[White \"Magnus_Fan\"]\n[Black \"Rival\"]\n[Result \"0-1\"]\n[TimeControl \"600\"]\n\n1. e4 {[%clk 0:09:58.5]} 1... e5 {[%clk 0:09:57.1]} 2. Qh5 {[%clk 0:09:50]} 2... Nc6 3. Qxe5+ Nxe5 0-1\n","time_control":"600","end_time":1733000000,"rated":true,"uuid":"aaaa-1111","time_class":"rapid","rules":"chess","white":{"rating":1200,"result":"resigned","@id":"https://api.chess.com/pub/player/magnus_fan","username":"Magnus_Fan","uuid":"u1"},"black":{"rating":1250,"result":"win","@id":"https://api.chess.com/pub/player/rival","username":"Rival","uuid":"u2"}},
          {"url":"https://www.chess.com/game/live/222","pgn":"[Event \"Live Chess\"]\n[White \"Rival\"]\n[Black \"magnus_fan\"]\n[Result \"1-0\"]\n\n1. f3 e5 2. g4 Qh4# 0-1\n","end_time":1733100000,"uuid":"bbbb-2222","rules":"chess","white":{"username":"Rival"},"black":{"username":"magnus_fan"}},
          {"url":"https://www.chess.com/game/live/333","pgn":"[White \"Magnus_Fan\"]\n[Black \"Other\"]\n[Result \"1-0\"]\n\n1. e4 1-0\n","end_time":1733200000,"uuid":"cccc-3333","rules":"chess960","white":{"username":"Magnus_Fan"},"black":{"username":"Other"}},
          {"url":"https://www.chess.com/game/daily/444","end_time":1733300000,"rules":"chess","white":{"username":"Magnus_Fan"},"black":{"username":"Other"}}
        ]}
    """.trimIndent()

    @Test
    fun readsChessComArchivesAndGames() {
        assertEquals(2, ChessCom.parseArchives(archives).size)
        assertTrue(ChessCom.parseArchives(archives).last().endsWith("2024/12"))
        assertEquals("https://api.chess.com/pub/player/magnus_fan/games/archives", ChessCom.archivesUrl(" Magnus_Fan "))

        val games = ChessCom.parseGames(month)
        // The daily game without PGN is left out.
        assertEquals(3, games.size)
        assertEquals("aaaa-1111", games[0].id)
        assertEquals("Magnus_Fan", games[0].white)

        val analysable = ChessCom.toAnalysable(games, "magnus_fan")
        // Chess960 is left out; newest first.
        assertEquals(listOf("chesscom:bbbb-2222", "chesscom:aaaa-1111"), analysable.map { it.key })
        assertEquals(Side.BLACK, analysable[0].playerSide)
        assertEquals(Side.WHITE, analysable[1].playerSide)
        assertEquals("Rival", analysable[1].opponent)
        assertEquals(6, analysable[1].moves.size)
        assertEquals(1733000000_000L, analysable[1].playedAt)
    }

    /** A Lichess export, as /api/games/user/{username} sends it with Accept: application/x-chess-pgn. */
    private val lichessExport = """
        [Event "Rated Blitz game"]
        [Site "https://lichess.org/q7ZvsdUF"]
        [Date "2024.12.14"]
        [White "Georges"]
        [Black "Lichess_fan"]
        [Result "0-1"]
        [GameId "q7ZvsdUF"]
        [UTCDate "2024.12.14"]
        [UTCTime "18:02:11"]
        [WhiteElo "1620"]
        [BlackElo "1580"]
        [Variant "Standard"]
        [TimeControl "300+3"]
        [Termination "Normal"]

        1. e4 e5 2. Nf3 Nc6 3. Bc4 Nd4 4. Nxe5 Qg5 5. Nxf7 Qxg2 6. Rf1 Qxe4+ 7. Be2 Nf3# 0-1

        [Event "Casual Chess960 game"]
        [Site "https://lichess.org/xyz98765"]
        [White "Lichess_fan"]
        [Black "Someone"]
        [Result "0-1"]
        [Variant "Chess960"]
        [FEN "bbqnnrkr/pppppppp/8/8/8/8/PPPPPPPP/BBQNNRKR w KQkq - 0 1"]

        1. e4 0-1

        [Event "Rated Rapid game"]
        [Site "https://lichess.org/abcd1234"]
        [White "lichess_fan"]
        [Black "Bot"]
        [Result "1/2-1/2"]
        [Variant "Standard"]

        1. d4 d5 1/2-1/2


    """.trimIndent()

    @Test
    fun readsLichessExports() {
        val games = LichessGames.toAnalysable(lichessExport, "LICHESS_FAN")
        assertEquals(listOf("lichess:q7ZvsdUF", "lichess:abcd1234"), games.map { it.key })
        assertEquals(Side.BLACK, games[0].playerSide)
        assertEquals("Georges", games[0].opponent)
        assertEquals(14, games[0].moves.size)
        assertEquals(java.time.Instant.parse("2024-12-14T18:02:11Z").toEpochMilli(), games[0].playedAt)
        assertEquals(Side.WHITE, games[1].playerSide)
        assertEquals(
            "https://lichess.org/api/games/user/lichess_fan?max=20&moves=true&clocks=false&evals=false&opening=false",
            LichessGames.exportUrl("lichess_fan"),
        )
    }

    @Test
    fun checksUsernames() {
        assertTrue(GameImport.isValidUsername("Magnus_Fan-2"))
        assertTrue(GameImport.isValidUsername(" hikaru "))
        assertFalse(GameImport.isValidUsername("a"))
        assertFalse(GameImport.isValidUsername("no spaces"))
        assertFalse(GameImport.isValidUsername("../etc"))
        assertFalse(GameImport.isValidUsername(""))
    }

    @Test
    fun readsTheResultAndTheClock() {
        fun pgn(result: String, moves: String, extra: String = "") =
            app.notchess.core.pgn.Pgn.parseAll("[White \"A\"]\n[Black \"B\"]\n[Result \"$result\"]\n$extra\n$moves $result\n").single()
        val mate = GameImport.resultOf(pgn("0-1", "1. f3 e5 2. g4 Qh4#"))
        assertEquals(GameResult(Outcome.BLACK_WINS, EndReason.CHECKMATE), mate)
        val flagged = GameImport.resultOf(pgn("1-0", "1. e4 e5", "[Termination \"Time forfeit\"]"))
        assertEquals(GameResult(Outcome.WHITE_WINS, EndReason.TIMEOUT), flagged)
        assertEquals(GameResult(Outcome.WHITE_WINS, EndReason.RESIGNATION), GameImport.resultOf(pgn("1-0", "1. e4 e5")))
        assertEquals(GameResult(Outcome.DRAW, EndReason.AGREEMENT), GameImport.resultOf(pgn("1/2-1/2", "1. e4 e5")))
        assertEquals(null, GameImport.resultOf(pgn("*", "1. e4 e5")))

        assertEquals(TimeControl(3, 2), GameImport.timeControlOf("180+2"))
        assertEquals(TimeControl(10, 0), GameImport.timeControlOf("600"))
        assertEquals(null, GameImport.timeControlOf("30+0"))
        assertEquals(null, GameImport.timeControlOf("-"))
        assertEquals(null, GameImport.timeControlOf(null))
    }

    @Test
    fun keepsThePlayersOfALichessGame() {
        val pgn = """
            [Event "Rated blitz game"]
            [Site "https://lichess.org/AbCd1234"]
            [White "Rival_Fan"]
            [Black "Bob"]
            [Result "0-1"]
            [WhiteElo "1500"]
            [BlackElo "1620"]
            [TimeControl "180+2"]
            [UTCDate "2026.12.01"]
            [UTCTime "10:00:00"]

            1. f3 e5 2. g4 Qh4# 0-1
        """.trimIndent()
        val game = LichessGames.toAnalysable(pgn, "rival_fan").single()
        assertEquals("lichess:AbCd1234", game.key)
        assertEquals(Side.WHITE, game.playerSide)
        assertEquals("Rival_Fan", game.white)
        assertEquals("Bob", game.black)
        assertEquals(1500, game.whiteElo)
        assertEquals(1620, game.blackElo)
        assertEquals(TimeControl(3, 2), game.timeControl)
        assertEquals(GameResult(Outcome.BLACK_WINS, EndReason.CHECKMATE), game.result)
    }
}
