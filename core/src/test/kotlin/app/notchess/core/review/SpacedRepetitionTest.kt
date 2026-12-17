package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.review.SpacedRepetition.DAY_MS
import app.notchess.core.review.SpacedRepetition.EARLY_MS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpacedRepetitionTest {
    private val t0 = 1_700_000_000_000L

    @Test
    fun aNewReviewIsDueAtOnce() {
        val card = SpacedRepetition.new(t0)
        assertEquals(0, card.box)
        assertTrue(card.isDue(t0))
        assertEquals(ReviewStatus.DUE, card.status(t0))
        assertFalse(card.isDue(t0 - 1), "not before it was created")
    }

    @Test
    fun rightAnswersClimbTheBoxesUntilLearned() {
        var card = SpacedRepetition.new(t0)
        var now = t0
        val expectedDays = listOf(1, 3, 7, 16, 35)
        for ((i, days) in expectedDays.withIndex()) {
            card = SpacedRepetition.answer(card, correct = true, now = now)
            assertEquals(i + 1, card.box)
            assertEquals(now + days * DAY_MS - EARLY_MS, card.dueAt, "box ${i + 1} comes back after $days days")
            assertEquals(ReviewStatus.UPCOMING, card.status(now))
            assertFalse(card.isDue(card.dueAt - 1))
            assertTrue(card.isDue(card.dueAt))
            now = card.dueAt
        }
        card = SpacedRepetition.answer(card, correct = true, now = now)
        assertTrue(card.isLearned)
        assertEquals(ReviewStatus.LEARNED, card.status(now + 1000 * DAY_MS))
        assertFalse(card.isDue(Long.MAX_VALUE), "a learned position never comes back")
        assertEquals(6, card.answers)
        assertEquals(ReviewResult.RIGHT, card.lastResult)
        assertEquals(now, card.lastReviewedAt)
    }

    @Test
    fun aWrongAnswerSendsBackToTheFirstBoxSameDay() {
        var card = SpacedRepetition.new(t0)
        card = SpacedRepetition.answer(card, true, t0)
        card = SpacedRepetition.answer(card, true, card.dueAt)
        assertEquals(2, card.box)
        val now = card.dueAt + 5_000
        card = SpacedRepetition.answer(card, false, now)
        assertEquals(0, card.box)
        assertTrue(card.isDue(now), "missed: due again the same day")
        assertEquals(ReviewResult.WRONG, card.lastResult)
        assertEquals(1, card.lapses)
    }

    @Test
    fun aRepeatedMistakeBringsTheReviewBack() {
        var card = SpacedRepetition.new(t0)
        repeat(6) { card = SpacedRepetition.answer(card, true, t0 + it * 40 * DAY_MS) }
        assertTrue(card.isLearned)
        val later = t0 + 400 * DAY_MS
        card = SpacedRepetition.relapse(card, later)
        assertFalse(card.isLearned)
        assertTrue(card.isDue(later))
        assertEquals(1, card.lapses)
    }

    @Test
    fun paceIsNeutralUntilThePlayerHasAnswered() {
        assertEquals(1.0, SpacedRepetition.pace(emptyList()))
        assertEquals(1.0, SpacedRepetition.pace(List(4) { true }))
        assertEquals(1.0, SpacedRepetition.pace(List(10) { it % 3 != 0 }), "about two right out of three: neutral")
    }

    @Test
    fun manyRightAnswersStretchTheIntervals() {
        val strong = SpacedRepetition.pace(List(20) { true })
        assertEquals(SpacedRepetition.PACE_MAX, strong, 1e-9)
        val fewer = SpacedRepetition.pace(List(10) { true })
        assertTrue(fewer > 1.0 && fewer < strong, "fewer reviews, smaller boost ($fewer)")
        val card = SpacedRepetition.answer(SpacedRepetition.new(t0), true, t0)
        val fast = SpacedRepetition.answer(card.copy(), true, t0, pace = strong)
        assertEquals(t0 + 3 * DAY_MS - EARLY_MS, SpacedRepetition.answer(card, true, t0).dueAt)
        assertEquals(t0 + 5 * DAY_MS - EARLY_MS, fast.dueAt, "3 days × 1.5, rounded")
    }

    @Test
    fun aStrugglingPlayerSeesThemSooner() {
        val weak = SpacedRepetition.pace(List(10) { it < 3 })
        assertEquals(SpacedRepetition.PACE_MIN, weak, 1e-9)
        assertEquals(1 * DAY_MS - EARLY_MS, SpacedRepetition.intervalMs(1, weak), "never less than a day")
        assertEquals(6 * DAY_MS - EARLY_MS, SpacedRepetition.intervalMs(3, weak))
        assertEquals(0L, SpacedRepetition.intervalMs(0, 1.5), "box 0 stays the same day")
    }

    @Test
    fun trimDropsLearnedReviewsFirst() {
        data class R(val name: String, val created: Long, val learned: Boolean)
        val learned = SpacedRepetition.new(0).copy(box = SpacedRepetition.LEARNED_BOX)
        val open = SpacedRepetition.new(0)
        val items = listOf(R("a", 1, false), R("b", 2, true), R("c", 3, false), R("d", 4, true), R("e", 5, false))
        val schedule = { r: R -> if (r.learned) learned else open }
        assertEquals(items, SpacedRepetition.trim(items, 5, schedule) { it.created })
        assertEquals(listOf("a", "c", "d", "e"), SpacedRepetition.trim(items, 4, schedule) { it.created }.map { it.name })
        assertEquals(listOf("a", "c", "e"), SpacedRepetition.trim(items, 3, schedule) { it.created }.map { it.name })
        assertEquals(listOf("c", "e"), SpacedRepetition.trim(items, 2, schedule) { it.created }.map { it.name }, "then the oldest")
    }

    @Test
    fun theDrillAcceptsTheBestMoveOrAnyMate() {
        // Back-rank mate: Ra8# is the best move; Re8# is also mate.
        val position = Position.fromFen("6k1/5ppp/8/8/8/8/5PPP/R3R1K1 w - - 0 1")
        val best = Move.fromUci("a1a8")
        assertTrue(ReviewDrill.isRight(position, best, best))
        assertTrue(ReviewDrill.isRight(position, best, Move.fromUci("e1e8")), "another mate in one")
        assertFalse(ReviewDrill.isRight(position, best, Move.fromUci("g1f1")))
        assertFalse(ReviewDrill.isRight(position, best, Move.fromUci("a1a7")))
    }

    @Test
    fun positionKeyIgnoresTheMoveCounters() {
        val a = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3"
        val b = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 6 9"
        assertEquals(ReviewDrill.positionKey(a), ReviewDrill.positionKey(b))
        assertEquals("r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -", ReviewDrill.positionKey(a))
    }

    @Test
    fun theDrillStartsWithTheLongestOverdue() {
        data class R(val name: String, val due: Long, val created: Long)
        val items = listOf(R("late", 50, 1), R("early", 10, 3), R("tie-new", 10, 9), R("tie-old", 10, 2))
        val ordered = ReviewDrill.order(items, { SpacedRepetition.new(it.due) }, { it.created })
        assertEquals(listOf("tie-old", "early", "tie-new", "late"), ordered.map { it.name })
    }
}
