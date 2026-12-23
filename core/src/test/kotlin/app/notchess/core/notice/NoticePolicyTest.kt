package app.notchess.core.notice

import app.notchess.core.Language
import app.notchess.core.coach.DailyPlan
import app.notchess.core.coach.DailyTask
import app.notchess.core.coach.DayActivity
import app.notchess.core.coach.Streak
import app.notchess.core.coach.TaskKind
import app.notchess.core.course.CourseProgress
import app.notchess.core.course.Curriculum
import app.notchess.core.course.History
import app.notchess.core.course.StageKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoticePolicyTest {
    private val all = NoticeKind.entries.toSet()

    /** A Wednesday. */
    private val today = 20_810L

    private fun trained(vararg daysAgo: Int, day: Long = today) = daysAgo.map { DayActivity(day - it, puzzles = 6, games = 1) }

    private fun facts(
        days: List<DayActivity> = trained(1),
        day: Long = today,
        plan: DailyPlan? = null,
        progress: CourseProgress = CourseProgress(),
        reviewsDue: Int = 0,
        elo: Int = 850,
        lastScore: Double? = null,
        champion: History.Champion? = History.champions.first(),
    ) = NoticeFacts(day, days, plan, progress, reviewsDue, elo, settled = true, opponentElo = elo + 60, lastScore = lastScore, champion = champion)

    private fun choose(slot: NoticeSlot, facts: NoticeFacts, kinds: Set<NoticeKind> = all, hour: Int = 18, log: NoticeLog = NoticeLog()) =
        NoticePolicy.choose(slot, kinds, hour, facts, log)

    @Test
    fun knowsTheDayOfTheWeek() {
        assertEquals(4, facts(day = 0).weekday)
        assertEquals(java.time.LocalDate.ofEpochDay(today).dayOfWeek.value, facts().weekday)
        assertEquals(3, facts().weekday)
    }

    @Test
    fun aStreakCountsUpToYesterdayUntilThePlayerTrains() {
        assertEquals(3, Streak.length(trained(1, 2, 3, 5), today))
        assertEquals(4, Streak.length(trained(0, 1, 2, 3, 5), today))
        assertEquals(0, Streak.length(trained(2, 3), today))
        assertEquals(0, Streak.length(listOf(DayActivity(today)), today))
        assertEquals(listOf(false, false, false, true, true, true, false), Streak.week(trained(1, 2, 3), today).map { it.second })
    }

    @Test
    fun wakesThePhoneOnlyForWhatIsOn() {
        assertEquals(emptyMap(), NoticePolicy.hours(emptySet(), 18))
        assertEquals(mapOf(NoticeSlot.MAIN to 18), NoticePolicy.hours(setOf(NoticeKind.DAILY), 18))
        assertEquals(mapOf(NoticeSlot.MAIN to 18, NoticeSlot.SPARE to 12, NoticeSlot.EVENING to 20), NoticePolicy.hours(all, 18))
        // At midday the goals move to the evening, and late in the day the last call is the reminder itself.
        assertEquals(18, NoticePolicy.hours(all, 12)[NoticeSlot.SPARE])
        assertNull(NoticePolicy.hours(all, 21)[NoticeSlot.EVENING])
        assertEquals(NoticeKind.STREAK, choose(NoticeSlot.MAIN, facts(trained(1, 2)), hour = 21)?.kind)
    }

    @Test
    fun saysNothingToAPlayerWhoHasNotStarted() {
        for (slot in NoticeSlot.entries) assertNull(choose(slot, facts(days = emptyList())))
    }

    @Test
    fun remindsOfWhatIsLeftAndStopsOnceTheDayIsDone() {
        assertEquals(NoticeKind.DAILY, choose(NoticeSlot.MAIN, facts())?.kind)
        val begun = DailyPlan(listOf(DailyTask(TaskKind.STAGE, 1, 1), DailyTask(TaskKind.PUZZLES, 5, 5), DailyTask(TaskKind.GAME, 1, 0)))
        val notice = assertNotNull(choose(NoticeSlot.MAIN, facts(trained(0, 1), plan = begun)))
        assertEquals("Pour la terminer : une partie classée.".replace(" :", "\u00A0:"), notice.text.get(Language.FRENCH))
        assertEquals(NoticeTarget.PLAY, notice.target)
        val done = DailyPlan(begun.tasks.map { it.copy(done = it.target) })
        assertNull(choose(NoticeSlot.MAIN, facts(trained(0, 1), plan = done)))
        assertNull(choose(NoticeSlot.MAIN, facts(), kinds = setOf(NoticeKind.STREAK)))
    }

    @Test
    fun reviewsTakeTurnsWithTheReminder() {
        assertEquals(NoticeKind.REVIEWS, choose(NoticeSlot.MAIN, facts(reviewsDue = 4))?.kind)
        assertEquals(NoticeKind.DAILY, choose(NoticeSlot.MAIN, facts(trained(1, day = today + 1), day = today + 1, reviewsDue = 4))?.kind)
        assertEquals(NoticeKind.DAILY, choose(NoticeSlot.MAIN, facts(reviewsDue = 4), kinds = all - NoticeKind.REVIEWS)?.kind)
        // By itself it speaks up for a single position.
        assertEquals(NoticeKind.REVIEWS, choose(NoticeSlot.MAIN, facts(reviewsDue = 1), kinds = setOf(NoticeKind.REVIEWS))?.kind)
        assertNull(choose(NoticeSlot.MAIN, facts(reviewsDue = 0), kinds = setOf(NoticeKind.REVIEWS)))
    }

    @Test
    fun theStreakIsCalledOnlyWhenItIsAtStake() {
        val notice = assertNotNull(choose(NoticeSlot.EVENING, facts(trained(1, 2, 3))))
        assertEquals(NoticeKind.STREAK, notice.kind)
        assertTrue("3" in notice.title.english)
        assertNull(choose(NoticeSlot.EVENING, facts(trained(0, 1, 2))))
        assertNull(choose(NoticeSlot.EVENING, facts(trained(1))))
        assertNull(choose(NoticeSlot.EVENING, facts(trained(1, 2, 3)), kinds = all - NoticeKind.STREAK))
    }

    @Test
    fun goalsComeEveryOtherDayAtMost() {
        val first = assertNotNull(choose(NoticeSlot.SPARE, facts()))
        assertEquals(NoticeKind.GOALS, first.kind)
        val log = NoticeLog().after(first, today)
        assertNull(choose(NoticeSlot.SPARE, facts(trained(1, day = today + 1), day = today + 1), log = log))
        assertNotNull(choose(NoticeSlot.SPARE, facts(trained(1, day = today + 2), day = today + 2), log = log))
        // Not for a player who trained today, nor over a streak that has its own call.
        assertNull(choose(NoticeSlot.SPARE, facts(trained(0))))
        assertNull(choose(NoticeSlot.SPARE, facts(trained(1, 2))))
    }

    @Test
    fun goalsFollowThePlayer() {
        val world = Curriculum.worlds[2]
        fun titles(facts: NoticeFacts) = (0 until 12).mapNotNull { choose(NoticeSlot.SPARE, facts.copy(today = today + 2 * it, days = trained(1, day = today + 2 * it)))?.title?.english }.toSet()
        assertTrue("12 points from 900 Elo" in titles(facts(elo = 888)))
        assertTrue(titles(facts(elo = 820)).none { "points from" in it })
        assertTrue("Ready for a rematch?" in titles(facts(lastScore = 0.0)))
        assertTrue("Ready for a rematch?" !in titles(facts(lastScore = 1.0)))
        val before = CourseProgress(world.stages.filter { it.kind != StageKind.BOSS }.map { it.id }.toSet(), placedWorld = 3)
        assertTrue("The boss of world 3 is waiting" in titles(facts(progress = before)))
        assertTrue("Play like a world champion" !in titles(facts(champion = null)))
    }

    @Test
    fun callsBackLessAndLessThenStaysSilent() {
        val sent = (1..60).filter { away -> choose(NoticeSlot.MAIN, facts(trained(away)), kinds = setOf(NoticeKind.GOALS)) != null }
        assertEquals(NoticePolicy.COMEBACK_DAYS, sent)
        val withReminder = (1..60).filter { away -> choose(NoticeSlot.MAIN, facts(trained(away))) != null }
        assertEquals((1..7) + listOf(14, 30), withReminder)
        assertNull(choose(NoticeSlot.SPARE, facts(trained(3))))
    }

    @Test
    fun sumsUpTheWeekOnSunday() {
        val sunday = today + 4
        val facts = facts(listOf(DayActivity(sunday - 1, puzzles = 12, games = 2), DayActivity(sunday - 3, stages = 1, games = 1)), day = sunday)
        val notice = assertNotNull(choose(NoticeSlot.MAIN, facts))
        assertEquals(NoticeKind.WEEK, notice.kind)
        assertEquals("3 games, 12 puzzles, 1 stage.", notice.text.english)
        assertEquals("3 parties, 12 puzzles, 1 étape.", notice.text.french)
        assertNotEquals(NoticeKind.WEEK, choose(NoticeSlot.MAIN, facts, kinds = all - NoticeKind.WEEK)?.kind)
    }

    @Test
    fun theLogSurvivesASave() {
        val log = NoticeLog(today, 2, today - 1, NoticePicture.BOSS)
        assertEquals(log, NoticeLog.decode(log.encode()))
        assertEquals(NoticeLog(), NoticeLog.decode(null))
        assertEquals(NoticeLog(), NoticeLog.decode("?"))
    }

    /** A year of a player who trains now and then: never more than two a day, never twice the same words in a row, always short. */
    @Test
    fun aYearOfNoticesStaysWelcome() {
        val random = kotlin.random.Random(7)
        val stages = Curriculum.worlds.flatMap { it.stages }
        for (hour in listOf(7, 12, 18, 21)) {
            var log = NoticeLog()
            val days = ArrayList<DayActivity>()
            var done = 0
            var last = ""
            val kindsSeen = HashSet<NoticeKind>()
            for (day in today until today + 365) {
                var sent = 0
                val trains = random.nextInt(100) < 62
                val trainsAt = random.nextInt(8, 23)
                val hours = NoticePolicy.hours(all, hour)
                for ((slot, at) in hours.entries.sortedBy { it.value }) {
                    if (trains && at >= trainsAt && days.none { it.day == day }) {
                        done = minOf(done + 1, stages.size)
                        days += DayActivity(day, stages = 1, puzzles = random.nextInt(0, 30), games = random.nextInt(0, 3), reviews = random.nextInt(0, 4))
                    }
                    val facts = facts(
                        days = days,
                        day = day,
                        progress = CourseProgress(stages.take(done).map { it.id }.toSet()),
                        reviewsDue = random.nextInt(0, 14),
                        elo = 700 + done * 7,
                        lastScore = listOf(null, 0.0, 0.5, 1.0).random(random),
                        champion = History.champions.random(random),
                    )
                    val notice = NoticePolicy.choose(slot, all, hour, facts, log) ?: continue
                    log = log.after(notice, day)
                    sent++
                    kindsSeen += notice.kind
                    for (language in Language.entries) {
                        val title = notice.title.get(language)
                        val text = notice.text.get(language)
                        assertTrue(title.length <= 42, "title too long (${title.length}): $title")
                        assertTrue(text.length <= 84, "text too long (${text.length}): $text")
                        assertTrue(notice.action.get(language).length <= 20)
                    }
                    val words = notice.title.english + notice.text.english
                    assertNotEquals(last, words, "twice in a row on day ${day - today} at $hour")
                    last = words
                }
                assertTrue(sent <= NoticePolicy.MAX_A_DAY, "$sent on one day")
            }
            assertEquals(all, kindsSeen, "at $hour")
        }
    }
}
