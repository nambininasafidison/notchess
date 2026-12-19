package app.notchess.core.online

import app.notchess.core.Side
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrawOffersTest {
    private val start = OnlineGame(full(), me = Side.WHITE, stateAtMs = 0)

    private fun full() = GameFull(
        id = "g1",
        white = LichessPlayer("me", "Me", 1500, null),
        black = LichessPlayer("bob", "Bob", 1620, null),
        rated = true,
        speed = "rapid",
        clockInitialMs = 600_000,
        clockIncrementMs = 0,
        initialFen = null,
        state = BoardState(emptyList(), 600_000, 600_000, GameStatus.STARTED, null),
    )

    private val line = "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6 d2d3 f8c5 c2c3 d7d6 e1g1 e8g8 b1d2 a7a6 c4b3 c5a7 h2h3 h7h6 f1e1 f8e8 d2f1 c8e6 f1g3 d8d7 c1e3 a7e3"
        .split(' ')

    /** The state after the first [plies] moves of [line], with these flags. */
    private fun at(plies: Int, white: Boolean = false, black: Boolean = false) =
        start.update(BoardState(line.take(plies), 1, 1, GameStatus.STARTED, null, whiteOffersDraw = white, blackOffersDraw = black), plies.toLong())

    /** Feeds the states one after the other, as the stream does. */
    private fun follow(vararg states: OnlineGame): DrawOffers {
        var offers = DrawOffers()
        var before: OnlineGame? = null
        for (s in states) {
            offers = offers.next(before, s)
            before = s
        }
        return offers
    }

    @Test
    fun aDeclinedOfferStaysDeclinedThoughNoStateSaysSo() {
        val offered = follow(at(4), at(4, black = true))
        assertTrue(offered.byOpponent)
        val declined = offered.declined()
        assertFalse(declined.byOpponent)
        // Another state with the old flag (a takeback request, the clocks): still declined.
        assertFalse(declined.next(at(4, black = true), at(4, black = true)).byOpponent)
    }

    @Test
    fun movingAnswersTheOpponentsOffer() {
        // Black offers, then White moves: the state of that move still carries the offer.
        val offers = follow(at(4), at(4, black = true), at(5, black = true))
        assertFalse(offers.byOpponent)
        // Black's next move, without the flag: nothing comes back.
        assertFalse(offers.next(at(5, black = true), at(6)).byOpponent)
    }

    @Test
    fun anOfferMadeBeforeMovingLastsUntilAnswered() {
        // Black offers on their turn, then moves: the offer is still on.
        assertTrue(follow(at(5), at(5, black = true), at(6, black = true)).byOpponent)
        // An offer sent with a move.
        assertTrue(follow(at(5), at(6, black = true)).byOpponent)
    }

    @Test
    fun theOpponentsMoveAnswersMyOffer() {
        val mine = follow(at(4), at(4, white = true))
        assertTrue(mine.byMe)
        assertEquals(4, mine.myLastOfferPly)
        assertTrue(mine.next(at(4, white = true), at(5, white = true)).byMe)
        val answered = follow(at(4), at(4, white = true), at(5, white = true), at(6, white = true))
        assertFalse(answered.byMe)
        assertEquals(4, answered.myLastOfferPly)
    }

    @Test
    fun aNewOfferWaitsTwentyPlies() {
        val answered = follow(at(4), at(4, white = true), at(5, white = true), at(6, white = true))
        assertFalse(answered.canOffer(at(6)))
        assertFalse(answered.canOffer(at(24)))
        assertTrue(answered.canOffer(at(25)))
        assertTrue(DrawOffers().canOffer(at(2)))
        assertFalse(DrawOffers().canOffer(at(1)))
        // Never to the Lichess AI, which does not take draws.
        val ai = OnlineGame(full().copy(black = LichessPlayer(null, "Stockfish 3", null, null, aiLevel = 3)), Side.WHITE, stateAtMs = 0)
        assertFalse(DrawOffers().canOffer(ai.update(BoardState(line.take(4), 1, 1, GameStatus.STARTED, null), 1)))
    }

    @Test
    fun theEndClearsTheOffers() {
        val over = start.update(BoardState(line.take(6), 1, 1, GameStatus.RESIGN, Side.WHITE, blackOffersDraw = true), 1)
        val offers = follow(at(6), at(6, black = true), over)
        assertFalse(offers.byOpponent || offers.byMe)
    }
}
