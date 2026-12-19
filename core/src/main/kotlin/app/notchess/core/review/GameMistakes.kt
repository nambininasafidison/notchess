package app.notchess.core.review

import app.notchess.core.play.MistakeContext
import app.notchess.core.play.ReviewItem

/** The mistakes of a finished game, to replay them from its report. */
object GameMistakes {
    /**
     * The mistakes, misses and blunders of the player in [record] (of both sides on the free
     * board), in the order of the game, each with the moves that led to it and what the
     * analysis knows of the best move and of the punishment. Empty before the analysis.
     */
    fun of(record: GameRecord): List<ReviewItem> {
        if (!record.analysed) return emptyList()
        val positions = record.positions()
        val sides = GameReport.keySides(record)
        val gameId = record.toAnalysable().key
        val items = ArrayList<ReviewItem>()
        for ((ply, move) in record.moves.withIndex()) {
            if (ply + 1 >= positions.size) break
            val note = record.notes[ply] ?: continue
            val quality = note.quality?.takeIf { it.isReview } ?: continue
            val best = note.best?.takeIf { it != move && positions[ply].isLegal(it) } ?: continue
            if (record.sideOf(ply) !in sides) continue
            val leadStart = maxOf(0, ply - MistakeContext.LEAD_PLIES)
            val context = MistakeContext(
                leadFen = positions[leadStart].toFen().takeIf { leadStart < ply },
                lead = record.moves.subList(leadStart, ply).toList(),
                bestLine = listOf(best),
                refutation = MistakeContext.legalLine(positions[ply + 1], listOfNotNull(note.refutation)),
                gameId = gameId,
                ply = ply,
            )
            items += ReviewItem(positions[ply].toFen(), move, best, quality, context)
        }
        return items
    }
}
