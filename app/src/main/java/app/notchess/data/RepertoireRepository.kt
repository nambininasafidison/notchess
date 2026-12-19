package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.repertoire.Repertoire
import app.notchess.core.repertoire.RepertoireCard
import app.notchess.core.repertoire.RepertoireLine
import app.notchess.core.repertoire.RepertoireTraining
import app.notchess.core.review.ReviewResult
import app.notchess.core.review.ReviewSchedule
import app.notchess.core.review.SpacedRepetition

/**
 * The player's opening repertoire and the schedule of its training, saved on the phone.
 * Screens observe [repertoire] and [schedules] (Compose state).
 */
class RepertoireRepository(
    private val store: KeyValueStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    var repertoire by mutableStateOf(Repertoire(loadLines()))
        private set

    /** The schedule of each card trained at least once, by card id. */
    var schedules by mutableStateOf(loadSchedules())
        private set

    fun now(): Long = clock()

    /** Adds [moves] played with [side]; false if the repertoire already had them. */
    fun add(side: Side, moves: List<Move>): Boolean {
        val updated = repertoire.with(RepertoireLine(side, moves, clock()))
        if (updated === repertoire) return false
        repertoire = updated
        saveLines()
        return true
    }

    fun remove(line: RepertoireLine) {
        repertoire = repertoire.without(line)
        saveLines()
        // The cards no line reaches any more lose their schedule.
        val ids = Side.entries.flatMap { repertoire.cards(it) }.map { it.id }.toSet()
        schedules = schedules.filterKeys { it in ids }
        saveSchedules()
    }

    /** Cards due now, for [side] or both. */
    fun dueCount(side: Side? = null): Int = RepertoireTraining.dueCards(repertoire, schedules, clock(), side)

    /** The schedule of [card], new cards included. */
    fun scheduleOf(card: RepertoireCard, line: RepertoireLine): ReviewSchedule =
        RepertoireTraining.scheduleOf(card, schedules, line.addedAt)

    /**
     * The player's answer on [card] of [line]: a due card moves up the schedule if found,
     * back to the first box if missed; a card not due yet only goes back when missed.
     */
    fun answer(card: RepertoireCard, line: RepertoireLine, right: Boolean) {
        val now = clock()
        val current = scheduleOf(card, line)
        if (right && !current.isDue(now)) return
        schedules = schedules + (card.id to SpacedRepetition.answer(current, right, now))
        saveSchedules()
    }

    private fun loadLines(): List<RepertoireLine> = store.get(KEY_LINES).orEmpty().lines().mapNotNull { text ->
        val parts = text.split('|')
        if (parts.size != 3) return@mapNotNull null
        val side = when (parts[0]) {
            "w" -> Side.WHITE
            "b" -> Side.BLACK
            else -> return@mapNotNull null
        }
        val moves = parts[1].split(' ').filter { it.isNotBlank() }.map { runCatching { Move.fromUci(it) }.getOrNull() ?: return@mapNotNull null }
        RepertoireLine(side, moves, parts[2].toLongOrNull() ?: 0L).takeIf { moves.isNotEmpty() }
    }

    private fun saveLines() {
        store.put(KEY_LINES, repertoire.lines.joinToString("\n") { line ->
            "${if (line.side == Side.WHITE) "w" else "b"}|${line.moves.joinToString(" ") { it.uci }}|${line.addedAt}"
        })
    }

    /** One line per card: id, box, due, last result, last review, answers, lapses, by tabs. */
    private fun loadSchedules(): Map<String, ReviewSchedule> = store.get(KEY_CARDS).orEmpty().lines().mapNotNull { text ->
        val parts = text.split('\t')
        if (parts.size != 7) return@mapNotNull null
        runCatching {
            parts[0] to ReviewSchedule(
                box = parts[1].toInt().coerceIn(0, SpacedRepetition.LEARNED_BOX),
                dueAt = parts[2].toLong(),
                lastResult = when (parts[3]) {
                    "R" -> ReviewResult.RIGHT
                    "W" -> ReviewResult.WRONG
                    else -> null
                },
                lastReviewedAt = parts[4].toLongOrNull(),
                answers = parts[5].toInt(),
                lapses = parts[6].toInt(),
            )
        }.getOrNull()
    }.toMap()

    private fun saveSchedules() {
        store.put(KEY_CARDS, schedules.entries.joinToString("\n") { (id, s) ->
            val last = when (s.lastResult) {
                ReviewResult.RIGHT -> "R"
                ReviewResult.WRONG -> "W"
                null -> ""
            }
            listOf(id, s.box, s.dueAt, last, s.lastReviewedAt ?: "", s.answers, s.lapses).joinToString("\t")
        })
    }

    private companion object {
        const val KEY_LINES = "repertoire_lines"
        const val KEY_CARDS = "repertoire_cards"
    }
}
