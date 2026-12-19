package app.notchess.core.repertoire

import app.notchess.core.EndReason
import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.core.review.SpacedRepetition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RepertoireTest {
    private fun san(moves: String): List<Move> = Game.fromMoves(moves).moves.map { it.move }

    private fun line(side: Side, moves: String, at: Long = 0L) = RepertoireLine(side, san(moves), at)

    private val italian = line(Side.WHITE, "e4 e5 Nf3 Nc6 Bc4")
    private val sicilian = line(Side.WHITE, "e4 c5 Nf3 d6 d4")
    private val caro = line(Side.BLACK, "e4 c6 d4 d5")
    private val repertoire = Repertoire(listOf(italian, sicilian, caro))

    @Test
    fun movesAtAPositionAreTheLinesMoves() {
        assertEquals(san("e4").toSet(), repertoire.movesAt(Side.WHITE, Position.START))
        val afterE4 = Position.START.play(san("e4").single())
        assertEquals(san("e4 e5").drop(1).toSet() + san("e4 c5").drop(1).toSet(), repertoire.movesAt(Side.WHITE, afterE4))
        assertEquals(san("e4 c6").drop(1).toSet(), repertoire.movesAt(Side.BLACK, afterE4))
    }

    @Test
    fun cardsAreThePlayersPositionsOnce() {
        val white = repertoire.cards(Side.WHITE)
        // 1.e4 (shared), then 2.Nf3 and 3.Bc4 / 3.d4 in each line.
        assertEquals(5, white.size)
        assertEquals(emptyList(), white.first().path)
        assertTrue(white.all { it.moves.size == 1 })
        val black = repertoire.cards(Side.BLACK)
        assertEquals(2, black.size)
        assertEquals(listOf(1, 3), repertoire.cardsOf(caro).map { it.first })
    }

    @Test
    fun aGameLeavesTheRepertoireByThePlayerOrTheOpponent() {
        // The opponent leaves with 2...d6 instead of 2...Nc6.
        val opponent = repertoire.match(Side.WHITE, Position.START, san("e4 e5 Nf3 d6 d4"))
        assertEquals(3, opponent.followed)
        assertEquals(3, opponent.exit?.ply)
        assertEquals(false, opponent.exit?.byPlayer)
        assertEquals(san("e4 e5 Nf3 Nc6").drop(3), opponent.exit?.expected)
        // The player leaves with 2.Bc4 instead of 2.Nf3.
        val player = repertoire.match(Side.WHITE, Position.START, san("e4 e5 Bc4"))
        assertEquals(true, player.exit?.byPlayer)
        assertEquals(2, player.exit?.ply)
        // Followed to the end of the line: no exit.
        val full = repertoire.match(Side.WHITE, Position.START, san("e4 e5 Nf3 Nc6 Bc4 Bc5 c3"))
        assertEquals(5, full.followed)
        assertNull(full.exit)
        // Another start never meets the repertoire.
        assertNull(repertoire.match(Side.WHITE, Position.fromFen("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1"), san("e4")).exit)
    }

    @Test
    fun transpositionsMeetTheSameCard() {
        val rep = Repertoire(listOf(line(Side.BLACK, "d4 d5 c4 e6")))
        // 1.c4 e6 2.d4 d5 reaches the same position by another order.
        val game = rep.match(Side.BLACK, Position.START, san("c4"))
        assertEquals(0, game.followed)
        assertEquals(false, game.exit?.byPlayer)
    }

    @Test
    fun addingALineReplacesTheOnesItExtends() {
        val short = line(Side.WHITE, "e4 e5 Nf3")
        val rep = Repertoire(listOf(short))
        val longer = rep.with(line(Side.WHITE, "e4 e5 Nf3 Nc6 Bb5"))
        assertEquals(1, longer.lines.size)
        assertEquals(5, longer.lines.single().moves.size)
        // A line already there, or its start, adds nothing.
        assertSame(longer, longer.with(line(Side.WHITE, "e4 e5")))
        assertEquals(0, longer.without(longer.lines.single()).lines.size)
    }

    @Test
    fun trainingAsksTheDueLinesFirst() {
        val now = 10 * SpacedRepetition.DAY_MS
        // Every card new: every line is due.
        assertEquals(3, RepertoireTraining.plan(repertoire, emptyMap(), now).size)
        assertEquals(7, RepertoireTraining.dueCards(repertoire, emptyMap(), now))
        // The Caro-Kann learned: only the white lines are left.
        val learned = repertoire.cards(Side.BLACK).associate { it.id to SpacedRepetition.new(0).copy(box = SpacedRepetition.LEARNED_BOX) }
        val plan = RepertoireTraining.plan(repertoire, learned, now)
        assertTrue(plan.all { it.side == Side.WHITE })
        assertEquals(3, RepertoireTraining.plan(repertoire, learned, now, all = true).size)
        assertEquals(listOf(caro), RepertoireTraining.plan(repertoire, emptyMap(), now, side = Side.BLACK))
    }

    @Test
    fun aRepertoireComesFromThePlayersHabits() {
        fun game(moves: String, side: Side, at: Long) = GameRecord(at, side, 1500, GameResult(Outcome.DRAW, EndReason.AGREEMENT), san(moves))
        val games = listOf(
            game("e4 e5 Nf3 Nc6 Bc4 Bc5", Side.WHITE, 1),
            game("e4 e5 Nf3 Nc6 Bc4 Nf6", Side.WHITE, 2),
            game("e4 c5 Nf3 d6 d4", Side.WHITE, 3),
            game("e4 c5 Nf3 Nc6 d4", Side.WHITE, 4),
            game("d4 d5 c4", Side.WHITE, 5),
            game("e4 c6 d4 d5", Side.BLACK, 6),
        )
        val lines = RepertoireBuilder.fromGames(games, Side.WHITE, now = 99)
        assertEquals(listOf(san("e4 e5 Nf3 Nc6 Bc4"), san("e4 c5 Nf3")), lines.map { it.moves })
        assertTrue(lines.all { it.side == Side.WHITE && it.addedAt == 99L })
        // Lines already known are not suggested again; once seen in one game is not a habit.
        assertEquals(listOf(san("e4 c5 Nf3")), RepertoireBuilder.fromGames(games, Side.WHITE, 99, Repertoire(listOf(italian))).map { it.moves })
        assertTrue(RepertoireBuilder.fromGames(games, Side.BLACK, 99).isEmpty())
        assertTrue(RepertoireBuilder.fromGames(games.map { it.copy(kind = GameKind.FREE_BOARD) }, Side.WHITE, 99).isEmpty())
    }
}
