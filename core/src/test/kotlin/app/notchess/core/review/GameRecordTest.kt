package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.coach.MoveJudgement
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.online.AnalysableGame
import app.notchess.core.online.AnalysedMove
import app.notchess.core.online.GameAnalysis
import app.notchess.core.online.TimeControl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameRecordTest {
    private val moves = "e2e4 e7e5 g1f3 d7d6 f1c4 c8g4 b1c3 g7g6 f3e5 g4d1 c4f7 e8e7 c3d5".split(' ').map(Move::fromUci)

    /** Légal's mate, White's moves judged; 5.Nxe5!! is brilliant, 2…d6 was an opponent move. */
    private val record = GameRecord(
        finishedAt = 1_734_000_000_000L,
        playerSide = Side.WHITE,
        opponentElo = 1275,
        result = GameResult(Outcome.WHITE_WINS, EndReason.CHECKMATE),
        moves = moves,
        accuracy = 91.5,
        rated = true,
        notes = mapOf(
            0 to MoveNote(MoveQuality.BEST, 100.0, Score.Centipawns(30)),
            2 to MoveNote(MoveQuality.EXCELLENT, 98.0, Score.Centipawns(40)),
            4 to MoveNote(MoveQuality.GOOD, 92.0, Score.Centipawns(20)),
            6 to MoveNote(MoveQuality.MISTAKE, 70.0, Score.Centipawns(-150), best = Move.fromUci("h2h3")),
            8 to MoveNote(MoveQuality.BRILLIANT, 100.0, Score.Centipawns(350)),
            10 to MoveNote(MoveQuality.BEST, 100.0, Score.Mate(2)),
            12 to MoveNote(MoveQuality.BEST, 100.0, Score.Mate(1)),
        ),
    )

    @Test
    fun encodesAndDecodesAGame() {
        val decoded = GameRecord.decode(record.encode())
        assertEquals(record, decoded)
        val custom = record.copy(startFen = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1", moves = listOf(Move.fromUci("d1d5")), notes = emptyMap(), accuracy = null, rated = false)
        assertEquals(custom, GameRecord.decode(custom.encode()))
        val blunder = custom.copy(notes = mapOf(0 to MoveNote(MoveQuality.BLUNDER, 12.5, Score.Mate(-3), Move.fromUci("d1h5"), Move.fromUci("e6d5"))))
        assertEquals(blunder, GameRecord.decode(blunder.encode()))
        val waiting = custom.copy(analysed = false, counted = false)
        assertEquals(waiting, GameRecord.decode(waiting.encode()))
    }

    @Test
    fun encodesEverythingAGameOfAnyKindKeeps() {
        val online = record.copy(
            kind = GameKind.ONLINE,
            whiteName = "Alice | the first",
            blackName = "Bob",
            whiteElo = 1510,
            blackElo = 1488,
            timeControl = TimeControl(3, 2),
            externalId = "lichess:abcd1234",
            opponentAccuracy = 77.25,
            opening = Opening("C41", "Philidor Defense"),
            analysedAt = 1_734_000_100_000L,
        )
        val decoded = GameRecord.decode(online.encode())!!
        assertEquals(online.copy(whiteName = "Alice / the first"), decoded, "a name cannot break the line format")
        val journey = record.copy(kind = GameKind.JOURNEY, stageId = "w03-boss", counted = false)
        assertEquals(journey, GameRecord.decode(journey.encode()))
        val free = record.copy(kind = GameKind.FREE_BOARD, opponentElo = 0, rated = false)
        assertEquals(free, GameRecord.decode(free.encode()))
        assertTrue(free.bothSidesMine)
    }

    @Test
    fun aGameOfTheFirstFormatIsAnalysedAgainForBothSidesButCountsOnce() {
        val old = "game-v1\nat=5\nside=w\nelo=900\nresult=WHITE_WINS:RESIGNATION\nmoves=e2e4\nrated=1\naccuracy=88.00\nnotes=0:BEST:100.00:c30:"
        val decoded = GameRecord.decode(old)!!
        assertFalse(decoded.analysed, "judged on the player's side only: analysed again")
        assertTrue(decoded.notes.isEmpty())
        assertTrue(decoded.counted, "its mistakes already went to the reviews")
        assertEquals(88.0, decoded.accuracy, "the lists still show the accuracy")
        assertEquals(GameKind.STOCKFISH, decoded.kind)
        val current = GameRecord.decode(old.replace("game-v1", "game-v2"))!!
        assertTrue(current.analysed)
        assertEquals(MoveNote(MoveQuality.BEST, 100.0, Score.Centipawns(30)), current.notes[0])
        val waiting = GameRecord.decode("$old\nanalysed=0".replace("notes=0:BEST:100.00:c30:\n", ""))!!
        assertFalse(waiting.analysed)
        assertFalse(waiting.counted)
    }

    @Test
    fun theAnalysisCanBeDroppedAndMadeAgain() {
        val light = record.copy(opponentAccuracy = 60.0, opening = Opening("C41", "Philidor Defense"), analysedAt = 9L).withoutAnalysis()
        assertFalse(light.analysed)
        assertTrue(light.notes.isEmpty())
        assertNull(light.analysedAt)
        assertEquals(91.5, light.accuracy, "the lists still show the accuracy")
        assertEquals(60.0, light.accuracyOf(Side.BLACK))
        assertEquals(Opening("C41", "Philidor Defense"), light.opening)
        assertTrue(light.counted, "dropping the analysis does not count the game again")
        assertEquals(light, GameRecord.decode(light.encode()))
    }

    @Test
    fun theAnalysisFillsTheNotes() {
        val fresh = record.copy(notes = emptyMap(), accuracy = null, analysed = false)
        val hung = Move.fromUci("c3d5")
        val analysis = GameAnalysis(
            fresh.toAnalysable(),
            moves = listOf(
                AnalysedMove(0, moves[0], Score.Centipawns(30), Move.fromUci("e2e4"), judgement(moves[0], MoveQuality.BEST, Score.Centipawns(30))),
                AnalysedMove(1, moves[1], Score.Centipawns(25), Move.fromUci("c7c5"), judgement(moves[1], MoveQuality.BOOK, Score.Centipawns(-25))),
                AnalysedMove(2, moves[2], Score.Centipawns(-200), Move.fromUci("d2d4"), judgement(moves[2], MoveQuality.MISTAKE, Score.Centipawns(-200), refutation = hung)),
                AnalysedMove(3, moves[3], Score.Centipawns(-180), null),
            ),
            reviews = emptyList(),
            opening = Opening("C20", "King's Pawn Game"),
        )
        val done = fresh.withAnalysis(analysis, now = 42L)
        assertTrue(done.analysed)
        assertEquals(42L, done.analysedAt)
        assertEquals(analysis.accuracy, done.accuracy)
        assertEquals(analysis.accuracyOf(Side.BLACK), done.opponentAccuracy)
        assertEquals(Opening("C20", "King's Pawn Game"), done.opening)
        assertEquals(MoveNote(MoveQuality.BEST, 100.0, Score.Centipawns(30)), done.notes[0], "no best move kept when the best was played")
        assertEquals(MoveQuality.BOOK, done.notes.getValue(1).quality, "the opponent's moves are judged too")
        assertEquals(Score.Centipawns(25), done.notes.getValue(1).eval, "evaluations stay the player's")
        assertEquals(MoveNote(eval = Score.Centipawns(-180)), done.notes[3], "a move not judged keeps its evaluation only")
        val mistake = done.notes.getValue(2)
        assertEquals(Move.fromUci("d2d4"), mistake.best)
        assertEquals(hung, mistake.refutation)
        assertEquals(listOf(0, 1, 2, 3), GameReport.winCurve(done).map { it.first })
    }

    @Test
    fun theCoachExplainsAJudgedMoveFromTheReport() {
        // 1.e4 d5 2.Qg4?? Bxg4: the queen hangs.
        val game = GameRecord(
            finishedAt = 1L,
            playerSide = Side.WHITE,
            opponentElo = 900,
            result = GameResult(Outcome.BLACK_WINS, EndReason.RESIGNATION),
            moves = "e2e4 d7d5 d1g4 c8g4".split(' ').map(Move::fromUci),
            notes = mapOf(
                0 to MoveNote(MoveQuality.BEST, 100.0, Score.Centipawns(30)),
                1 to MoveNote(eval = Score.Centipawns(40)),
                2 to MoveNote(MoveQuality.BLUNDER, 5.0, Score.Centipawns(-900), best = Move.fromUci("e4d5"), refutation = Move.fromUci("c8g4")),
                3 to MoveNote(eval = Score.Centipawns(-900)),
            ),
        )
        val positions = game.positions()
        val english = GameReport.explanation(game, positions, 2, Language.ENGLISH)!!.joinToString("") { it.text }
        assertTrue("exd5" in english && "Bxg4" in english, english)
        val french = GameReport.explanation(game, positions, 2, Language.FRENCH)!!.joinToString("") { it.text }
        assertTrue("Fxg4" in french, french)
        assertNull(GameReport.explanation(game, positions, 3, Language.ENGLISH), "a move not judged is not explained")
        assertEquals("That's Stockfish's move.", GameReport.explanation(game, positions, 0, Language.ENGLISH)!!.joinToString("") { it.text })

        // The opponent's moves are described by colour, from their point of view.
        val judged = game.copy(notes = game.notes + (1 to MoveNote(MoveQuality.MISTAKE, 60.0, Score.Centipawns(40), best = Move.fromUci("e7e5"))))
        val black = GameReport.explanation(judged, positions, 1, Language.ENGLISH)!!.joinToString("") { it.text }
        assertEquals("The best move was e5.", black)
        val vague = game.copy(notes = game.notes + (1 to MoveNote(MoveQuality.MISTAKE, 60.0, Score.Centipawns(40))))
        assertEquals("This move hurts Black's position.", GameReport.explanation(vague, positions, 1, Language.ENGLISH)!!.joinToString("") { it.text })
        // On the free board, both sides are named.
        val free = vague.copy(kind = GameKind.FREE_BOARD)
        assertEquals("Ce coup abîme la position des Noirs.", GameReport.explanation(free, positions, 1, Language.FRENCH)!!.joinToString("") { it.text })
        val white = free.copy(notes = free.notes + (2 to MoveNote(MoveQuality.BLUNDER, 5.0, Score.Centipawns(-900))))
        assertEquals("This move hurts White's position.", GameReport.explanation(white, positions, 2, Language.ENGLISH)!!.joinToString("") { it.text })
    }

    private fun judgement(move: Move, quality: MoveQuality, after: Score, refutation: Move? = null) = MoveJudgement(
        played = move,
        quality = quality,
        winBefore = if (quality == MoveQuality.BEST) after.winPercent() else 55.0,
        winAfter = after.winPercent(),
        bestMove = null,
        refutation = refutation,
        scoreAfter = after,
    )

    @Test
    fun unreadableSavesAreIgnored() {
        assertNull(GameRecord.decode(null))
        assertNull(GameRecord.decode(""))
        assertNull(GameRecord.decode("game-v0\nat=1"))
        assertNull(GameRecord.decode("game-v1\nat=1\nside=w"))
    }

    @Test
    fun replaysThePositions() {
        val positions = record.positions()
        assertEquals(moves.size + 1, positions.size)
        assertTrue(positions.last().isCheckmate)
        assertTrue(record.isPlayerMove(0))
        assertFalse(record.isPlayerMove(1))
        val asBlack = record.copy(playerSide = Side.BLACK)
        assertTrue(asBlack.isPlayerMove(1))
        // A damaged move list stops the replay.
        val damaged = record.copy(moves = moves.take(2) + Move.fromUci("a1a8") + moves.drop(3))
        assertEquals(3, damaged.positions().size)
    }

    @Test
    fun countsThePlayersMovesByQuality() {
        val counts = GameReport.counts(record)
        assertEquals(MoveQuality.entries.toSet(), counts.keys)
        assertEquals(3, counts[MoveQuality.BEST])
        assertEquals(1, counts[MoveQuality.BRILLIANT])
        assertEquals(1, counts[MoveQuality.MISTAKE])
        assertEquals(0, counts[MoveQuality.BLUNDER])
        // The opponent's moves count for the opponent.
        val both = record.copy(notes = record.notes + (1 to MoveNote(MoveQuality.BLUNDER)) + (3 to MoveNote(MoveQuality.BOOK)))
        assertEquals(0, GameReport.counts(both)[MoveQuality.BLUNDER])
        assertEquals(1, GameReport.counts(both, Side.BLACK)[MoveQuality.BLUNDER])
        assertEquals(1, GameReport.counts(both, Side.BLACK)[MoveQuality.BOOK])
        assertEquals(0, GameReport.counts(both, Side.BLACK)[MoveQuality.BEST])
    }

    @Test
    fun keyMomentsAreTheTurningPoints() {
        val moments = GameReport.keyMoments(record)
        assertEquals(listOf(6, 8), moments.map { it.ply })
        assertEquals(MoveQuality.MISTAKE, moments[0].quality)
        assertTrue(moments[0].swing!! < -10, "the mistake lost winning chances (${moments[0].swing})")
        assertTrue(moments[1].swing!! > 10, "the brilliant move won some back")

        // The opponent's turning points are not the player's, except on the free board.
        val black = record.copy(notes = record.notes + (7 to MoveNote(MoveQuality.BLUNDER, 0.0, Score.Centipawns(400))))
        assertEquals(listOf(6, 8), GameReport.keyMoments(black).map { it.ply })
        val free = black.copy(kind = GameKind.FREE_BOARD)
        val all = GameReport.keyMoments(free)
        assertEquals(listOf(6, 7, 8), all.map { it.ply })
        assertTrue(all[1].swing!! < -10, "Black's blunder lost Black's chances (${all[1].swing})")
    }

    @Test
    fun keyMomentsKeepTheHeaviestWhenThereAreMany() {
        val notes = (0 until 20 step 2).associateWith { MoveNote(if (it == 10) MoveQuality.BLUNDER else MoveQuality.MISTAKE) }
        val long = record.copy(moves = List(20) { Move.fromUci("e2e4") }, notes = notes)
        val moments = GameReport.keyMoments(long, max = 3)
        assertEquals(3, moments.size)
        assertTrue(moments.any { it.quality == MoveQuality.BLUNDER })
        assertEquals(moments.sortedBy { it.ply }, moments, "in game order")
    }

    @Test
    fun theWinCurveFollowsTheKnownEvaluations() {
        val curve = GameReport.winCurve(record)
        assertEquals(listOf(0, 2, 4, 6, 8, 10, 12), curve.map { it.first })
        assertEquals(100.0, curve.last().second)
        assertTrue(curve[3].second < 40)
        val white = GameReport.whiteCurve(record.copy(playerSide = Side.BLACK))
        assertEquals(0.0, white.last().second, "as Black, the player's mate is White's loss")
    }

    @Test
    fun comesFromAGamePlayedOnASite() {
        val moves = listOf("f2f3", "e7e5", "g2g4", "d8h4").map(Move::fromUci)
        val played = AnalysableGame(
            key = "lichess:AbCd1234",
            startFen = null,
            moves = moves,
            playerSide = Side.WHITE,
            opponent = "Bob",
            playedAt = 1_700_000_000_000,
            result = GameResult(Outcome.BLACK_WINS, EndReason.CHECKMATE),
            white = "Rival_Fan",
            black = "Bob",
            whiteElo = 1500,
            blackElo = 1620,
            timeControl = TimeControl(3, 2),
        )
        val record = GameRecord.fromSite(played, GameKind.ONLINE, finishedAt = 1_700_000_000_000)!!
        assertEquals(GameKind.ONLINE, record.kind)
        assertEquals("lichess:AbCd1234", record.externalId)
        assertEquals(1620, record.opponentElo)
        assertEquals(0.0, record.playerScore)
        assertEquals("Rival_Fan", record.whiteName)
        assertEquals(TimeControl(3, 2), record.timeControl)
        // Not analysed nor counted yet: the report does both.
        assertFalse(record.analysed)
        assertFalse(record.counted)
        assertFalse(record.rated)
        assertEquals(record, GameRecord.decode(record.encode()))
        // A game without a known end is not kept.
        assertNull(GameRecord.fromSite(played.copy(result = null), GameKind.ONLINE, 0))
    }
}
