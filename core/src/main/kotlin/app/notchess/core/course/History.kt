package app.notchess.core.course

import app.notchess.core.LocalizedText
import app.notchess.core.course.lessons.historyChampions
import app.notchess.core.course.lessons.historyLessons

/**
 * The History section: the undisputed world champions in order, from Steinitz (1886) on.
 * Each chapter tells one champion through a key game of theirs, replayed on the board: a
 * lesson of [STEPS] steps whose finds are the champion's own moves. Chapters are open in
 * any order; the player's finished ones are kept apart from the journey's stages.
 */
object History {
    /** Steps of every chapter. */
    const val STEPS = 6

    /** One champion and the key game of their chapter. */
    data class Champion(
        /** Place in the line of undisputed champions: 1 for Steinitz. */
        val number: Int,
        val name: LocalizedText,
        /** Years as champion, such as "1927–1935, 1937–1946"; open-ended for the reigning one. */
        val reign: String,
        /** What this champion brought to chess, in one sentence. */
        val idea: LocalizedText,
        /** The chapter's game: "White–Black, Place Year". */
        val game: LocalizedText,
    ) {
        val id: String get() = chapterId(number)

        /** The chapter as a lesson stage, for the lesson screen. */
        val stage: Stage get() = Stage(id, StageKind.LESSON, name, STEPS)
    }

    /** Every champion, the first one first. */
    val champions: List<Champion> by lazy { historyChampions.sortedBy { it.number } }

    /** The chapters' lessons. */
    val lessons: List<Lesson> by lazy { historyLessons }

    fun champion(id: String): Champion? = champions.firstOrNull { it.id == id }

    /** True for a History chapter's id (not a journey stage). */
    fun isChapter(id: String): Boolean = champion(id) != null

    /** The chapter after [id], or null after the reigning champion. */
    fun next(id: String): Champion? = champions.dropWhile { it.id != id }.drop(1).firstOrNull()

    /** The first chapter not in [done], in order; null when all are done. */
    fun nextToRead(done: Set<String>): Champion? = champions.firstOrNull { it.id !in done }

    fun chapterId(number: Int): String = "h${number.toString().padStart(2, '0')}"
}
