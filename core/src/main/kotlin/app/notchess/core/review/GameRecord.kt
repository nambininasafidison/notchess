package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.CoachText
import app.notchess.core.coach.MoveJudgement
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.coach.TextPart
import app.notchess.core.online.AnalysableGame
import app.notchess.core.online.GameAnalysis
import java.util.Locale

/** What the coach knew about one move of a finished game. */
data class MoveNote(
    val quality: MoveQuality? = null,
    /** Accuracy of the move (0 to 100). */
    val accuracy: Double? = null,
    /** Evaluation after the move, from the player's point of view. */
    val eval: Score? = null,
    /** The best move in the position before, when known (mostly for errors). */
    val best: Move? = null,
    /** After an error: the opponent's best reply, what the move allowed. */
    val refutation: Move? = null,
)

/** A finished game against Stockfish, kept in the history for its report. */
data class GameRecord(
    /** When the game ended (epoch milliseconds); also the record's id. */
    val finishedAt: Long,
    val playerSide: Side,
    val opponentElo: Int,
    val result: GameResult,
    val moves: List<Move>,
    /** Starting position, null for the standard one. */
    val startFen: String? = null,
    /** The player's accuracy (0 to 100), null if no move was judged. */
    val accuracy: Double? = null,
    /** No help taken: the game counted for the Elo. */
    val rated: Boolean = true,
    /** What is known of each move, by ply (index in [moves]). */
    val notes: Map<Int, MoveNote> = emptyMap(),
    /** The coach has analysed the game (it does so once the game is over). */
    val analysed: Boolean = true,
) {
    val id: Long get() = finishedAt

    /** The game as the analyser takes it. */
    fun toAnalysable(): AnalysableGame = AnalysableGame("notchess:$id", startFen, moves, playerSide, playedAt = finishedAt)

    /** The game with what the analysis found: every move's evaluation, the player's moves judged. */
    fun withAnalysis(analysis: GameAnalysis): GameRecord {
        val found = HashMap<Int, MoveNote>()
        for (m in analysis.moves) {
            val judgement = m.judgement
            found[m.ply] = MoveNote(
                quality = judgement?.quality,
                accuracy = judgement?.accuracy,
                eval = m.evalAfter,
                best = m.best?.takeIf { judgement != null && it != m.move },
                refutation = judgement?.refutation?.takeIf { judgement.quality.isError },
            )
        }
        return copy(notes = found, accuracy = analysis.accuracy, analysed = true)
    }

    /** 1 win, 0.5 draw, 0 loss. */
    val playerScore: Double get() = result.scoreFor(playerSide)

    val startPosition: Position get() = startFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START

    /**
     * The positions along the game: the first is the start, then one after each move.
     * A move that is not legal (damaged save) ends the list.
     */
    fun positions(): List<Position> {
        val list = ArrayList<Position>(moves.size + 1)
        var position = startPosition
        list += position
        for (move in moves) {
            if (!position.isLegal(move)) break
            position = position.play(move)
            list += position
        }
        return list
    }

    /** True if move [ply] was the player's. */
    fun isPlayerMove(ply: Int): Boolean {
        val firstMover = startPosition.sideToMove
        val mover = if (ply % 2 == 0) firstMover else firstMover.opposite
        return mover == playerSide
    }

    fun encode(): String = buildString {
        appendLine(VERSION)
        appendLine("at=$finishedAt")
        appendLine("side=${if (playerSide == Side.WHITE) "w" else "b"}")
        appendLine("elo=$opponentElo")
        appendLine("result=${result.outcome.name}:${result.reason.name}")
        startFen?.let { appendLine("fen=$it") }
        appendLine("moves=${moves.joinToString(" ") { it.uci }}")
        accuracy?.let { appendLine("accuracy=${format(it)}") }
        appendLine("rated=${if (rated) 1 else 0}")
        if (!analysed) appendLine("analysed=0")
        appendLine(
            "notes=" + notes.entries.sortedBy { it.key }.joinToString(",") { (ply, n) ->
                listOf(
                    ply.toString(),
                    n.quality?.name.orEmpty(),
                    n.accuracy?.let(::format).orEmpty(),
                    n.eval?.let(::encodeScore).orEmpty(),
                    n.best?.uci.orEmpty(),
                    n.refutation?.uci.orEmpty(),
                ).joinToString(":")
            },
        )
    }

    companion object {
        private const val VERSION = "game-v1"

        /** Reads a saved game back; null if it is unreadable. */
        fun decode(text: String?): GameRecord? {
            if (text.isNullOrBlank()) return null
            val lines = text.lines()
            if (lines.firstOrNull() != VERSION) return null
            val values = lines.drop(1).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            return runCatching {
                val (outcome, reason) = values.getValue("result").split(':')
                GameRecord(
                    finishedAt = values.getValue("at").toLong(),
                    playerSide = if (values.getValue("side") == "w") Side.WHITE else Side.BLACK,
                    opponentElo = values.getValue("elo").toInt(),
                    result = GameResult(Outcome.valueOf(outcome), EndReason.valueOf(reason)),
                    moves = values["moves"].orEmpty().split(' ').filter { it.isNotBlank() }.map(Move::fromUci),
                    startFen = values["fen"]?.takeIf { it.isNotBlank() },
                    accuracy = values["accuracy"]?.toDoubleOrNull(),
                    rated = values["rated"] != "0",
                    notes = values["notes"].orEmpty().split(',').filter { it.isNotBlank() }.mapNotNull(::decodeNote).toMap(),
                    // Games saved before the analysis moved to the end of the game were judged move by move.
                    analysed = values["analysed"] != "0",
                )
            }.getOrNull()
        }

        private fun decodeNote(entry: String): Pair<Int, MoveNote>? {
            val parts = entry.split(':')
            if (parts.size < 5) return null
            val ply = parts[0].toIntOrNull() ?: return null
            return ply to MoveNote(
                quality = parts[1].takeIf { it.isNotEmpty() }?.let { runCatching { MoveQuality.valueOf(it) }.getOrNull() },
                accuracy = parts[2].toDoubleOrNull(),
                eval = decodeScore(parts[3]),
                best = parts[4].takeIf { it.isNotEmpty() }?.let { runCatching { Move.fromUci(it) }.getOrNull() },
                refutation = parts.getOrNull(5)?.takeIf { it.isNotEmpty() }?.let { runCatching { Move.fromUci(it) }.getOrNull() },
            )
        }

        /** "c35" for +0.35, "m-2" for being mated in 2. */
        fun encodeScore(score: Score): String = when (score) {
            is Score.Centipawns -> "c${score.value}"
            is Score.Mate -> "m${score.moves}"
        }

        fun decodeScore(text: String): Score? {
            if (text.length < 2) return null
            val value = text.substring(1).toIntOrNull() ?: return null
            return when (text[0]) {
                'c' -> Score.Centipawns(value)
                'm' -> Score.Mate(value)
                else -> null
            }
        }

        private fun format(value: Double) = String.format(Locale.ROOT, "%.2f", value)
    }
}

/** A turning point of a game: a brilliant move, a mistake or a blunder of the player. */
data class KeyMoment(
    val ply: Int,
    val quality: MoveQuality,
    /** Change in the player's winning chances caused by the move (percentage points), when known. */
    val swing: Double? = null,
)

/** What the post-game report shows, computed from the stored judgements (no engine). */
object GameReport {
    /** Qualities that make a key moment. */
    val KEY_QUALITIES = setOf(MoveQuality.BRILLIANT, MoveQuality.MISTAKE, MoveQuality.BLUNDER)

    /** Number of the player's moves of each quality, best first. */
    fun counts(record: GameRecord): Map<MoveQuality, Int> {
        val found = record.notes.filterKeys { it < record.moves.size && record.isPlayerMove(it) }
            .values.mapNotNull { it.quality }.groupingBy { it }.eachCount()
        return MoveQuality.entries.associateWith { found[it] ?: 0 }
    }

    /**
     * The player's winning chances (0 to 100) along the game, at each ply whose
     * evaluation is known, in order.
     */
    fun winCurve(record: GameRecord): List<Pair<Int, Double>> =
        record.notes.entries
            .filter { it.key < record.moves.size }
            .mapNotNull { (ply, note) -> note.eval?.let { ply to it.winPercent() } }
            .sortedBy { it.first }

    /**
     * The turning points, in game order: brilliant moves, mistakes and blunders. If
     * there are more than [max], the heaviest are kept (blunders, then brilliant moves,
     * then the biggest swings).
     */
    fun keyMoments(record: GameRecord, max: Int = 6): List<KeyMoment> {
        val curve = winCurve(record)
        val moments = record.notes.entries
            .filter { (ply, note) -> ply < record.moves.size && record.isPlayerMove(ply) && note.quality in KEY_QUALITIES }
            .map { (ply, note) -> KeyMoment(ply, note.quality!!, swing(curve, ply)) }
        if (moments.size <= max) return moments.sortedBy { it.ply }
        val weight = mapOf(MoveQuality.BLUNDER to 0, MoveQuality.BRILLIANT to 1, MoveQuality.MISTAKE to 2)
        return moments
            .sortedWith(compareBy<KeyMoment>({ weight[it.quality] ?: 3 }, { -(it.swing?.let(Math::abs) ?: 0.0) }, { it.ply }))
            .take(max)
            .sortedBy { it.ply }
    }

    /**
     * The coach's words on the player's move [ply], rebuilt from the stored analysis
     * ([positions] as [GameRecord.positions] gives them); null if the move was not judged.
     */
    fun explanation(record: GameRecord, positions: List<Position>, ply: Int, language: Language): List<TextPart>? {
        if (ply !in record.moves.indices || ply + 1 >= positions.size || !record.isPlayerMove(ply)) return null
        val note = record.notes[ply] ?: return null
        val quality = note.quality ?: return null
        val played = record.moves[ply]
        val scoreAfter = note.eval ?: Score.Centipawns(0)
        // The evaluation before the move is the one after the opponent's previous move.
        val scoreBefore = record.notes[ply - 1]?.eval ?: scoreAfter
        val judgement = MoveJudgement(
            played = played,
            quality = quality,
            winBefore = scoreBefore.winPercent(),
            winAfter = scoreAfter.winPercent(),
            bestMove = note.best ?: played.takeIf { quality == MoveQuality.BEST || quality == MoveQuality.BRILLIANT },
            refutation = note.refutation,
            scoreAfter = scoreAfter,
        )
        return CoachText.explain(positions[ply], positions[ply + 1], judgement, language)
    }

    /** Winning chances after [ply] minus those after the previous known ply. */
    private fun swing(curve: List<Pair<Int, Double>>, ply: Int): Double? {
        val after = curve.firstOrNull { it.first == ply }?.second ?: return null
        val before = curve.lastOrNull { it.first < ply }?.second ?: return null
        return after - before
    }
}
