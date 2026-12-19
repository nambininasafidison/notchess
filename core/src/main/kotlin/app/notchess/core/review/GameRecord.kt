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
import app.notchess.core.online.TimeControl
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

/** Where a game of the history comes from. The keys are saved: never change them. */
enum class GameKind(val key: String) {
    /** Against Stockfish, from the Play tab. */
    STOCKFISH("stockfish"),

    /** A journey game: a world's game or its boss. */
    JOURNEY("journey"),

    /** A game played out to the end inside a lesson. */
    LESSON("lesson"),

    /** The free board: one phone, both sides. */
    FREE_BOARD("free"),

    /** Online on Lichess, from the app. */
    ONLINE("online"),

    /** Brought back from Lichess or chess.com. */
    IMPORTED("imported");

    companion object {
        fun fromKey(key: String?): GameKind = entries.firstOrNull { it.key == key } ?: STOCKFISH
    }
}

/**
 * A finished game, kept in the history for its report: any game played in the app, online
 * or brought back from a chess site. The analysis ([notes]) is a cache: the history keeps it
 * for the games analysed last and drops it for older ones, which are analysed again when
 * their report opens.
 */
data class GameRecord(
    /** When the game ended (epoch milliseconds); also the record's id. */
    val finishedAt: Long,
    /** The side of the phone's owner; White on the free board, where they play both. */
    val playerSide: Side,
    /** Stockfish's strength for games against it, else the opponent's rating if known (0 if not). */
    val opponentElo: Int,
    val result: GameResult,
    val moves: List<Move>,
    /** Starting position, null for the standard one. */
    val startFen: String? = null,
    /** The player's accuracy (0 to 100), null until the game is analysed. */
    val accuracy: Double? = null,
    /** No help taken: the game counted for the Elo. */
    val rated: Boolean = true,
    /** What is known of each move, by ply (index in [moves]). */
    val notes: Map<Int, MoveNote> = emptyMap(),
    /** The analysis is at hand ([notes] filled). */
    val analysed: Boolean = true,
    val kind: GameKind = GameKind.STOCKFISH,
    /** Names of the players as the report shows them; null for the usual ones of [kind]. */
    val whiteName: String? = null,
    val blackName: String? = null,
    /** Ratings of the players when known (online and imported games). */
    val whiteElo: Int? = null,
    val blackElo: Int? = null,
    /** The clock of the game, null for a game without one. */
    val timeControl: TimeControl? = null,
    /** The journey or lesson stage the game belongs to. */
    val stageId: String? = null,
    /** The game on the site it comes from ("lichess:abcd1234"), to open it there and not import it twice. */
    val externalId: String? = null,
    /** The opponent's accuracy (Black's on the free board), null until the game is analysed. */
    val opponentAccuracy: Double? = null,
    /** The last named opening of the game, once analysed. */
    val opening: Opening? = null,
    /** The first analysis gave its mistakes to the reviews and its accuracy to the profile (only once). */
    val counted: Boolean = analysed,
    /** When the analysis was made, to keep the most recent ones. */
    val analysedAt: Long? = null,
) {
    val id: Long get() = finishedAt

    /** The game as the analyser takes it. */
    fun toAnalysable(): AnalysableGame = AnalysableGame(externalId ?: "notchess:$id", startFen, moves, playerSide, playedAt = finishedAt)

    /** The game with what the analysis found: every move's evaluation and verdict, both sides' accuracy. */
    fun withAnalysis(analysis: GameAnalysis, now: Long = finishedAt): GameRecord {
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
        return copy(
            notes = found,
            accuracy = analysis.accuracyOf(playerSide),
            opponentAccuracy = analysis.accuracyOf(playerSide.opposite),
            opening = analysis.opening ?: opening,
            analysed = true,
            analysedAt = now,
        )
    }

    /** The game without its analysis, which is made again when needed; the accuracies stay for the lists. */
    fun withoutAnalysis(): GameRecord = copy(notes = emptyMap(), analysed = false, analysedAt = null)

    /** Accuracy of [side], once analysed. */
    fun accuracyOf(side: Side): Double? = if (side == playerSide) accuracy else opponentAccuracy

    /** [side]'s rating when known: a site's rating, or Stockfish's strength in games against it. */
    fun ratingOf(side: Side): Int? {
        val stored = if (side == Side.WHITE) whiteElo else blackElo
        val engine = side != playerSide && !bothSidesMine && kind in ENGINE_KINDS
        return stored?.takeIf { it > 0 } ?: opponentElo.takeIf { engine && it > 0 }
    }

    /** Both sides are the phone's owner: no opponent, no victory or defeat of theirs. */
    val bothSidesMine: Boolean get() = kind == GameKind.FREE_BOARD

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

    /** The side that played move [ply]. */
    fun sideOf(ply: Int): Side {
        val firstMover = startPosition.sideToMove
        return if (ply % 2 == 0) firstMover else firstMover.opposite
    }

    /** True if move [ply] was the player's. */
    fun isPlayerMove(ply: Int): Boolean = sideOf(ply) == playerSide

    fun encode(): String = buildString {
        appendLine(VERSION)
        appendLine("at=$finishedAt")
        appendLine("side=${if (playerSide == Side.WHITE) "w" else "b"}")
        appendLine("elo=$opponentElo")
        appendLine("result=${result.outcome.name}:${result.reason.name}")
        startFen?.let { appendLine("fen=$it") }
        appendLine("moves=${moves.joinToString(" ") { it.uci }}")
        accuracy?.let { appendLine("accuracy=${format(it)}") }
        opponentAccuracy?.let { appendLine("accuracy2=${format(it)}") }
        appendLine("rated=${if (rated) 1 else 0}")
        if (!analysed) appendLine("analysed=0")
        appendLine("counted=${if (counted) 1 else 0}")
        analysedAt?.let { appendLine("analysedAt=$it") }
        appendLine("kind=${kind.key}")
        whiteName?.let { appendLine("white=${clean(it)}") }
        blackName?.let { appendLine("black=${clean(it)}") }
        whiteElo?.let { appendLine("whiteElo=$it") }
        blackElo?.let { appendLine("blackElo=$it") }
        timeControl?.let { appendLine("clock=${it.label}") }
        stageId?.let { appendLine("stage=$it") }
        externalId?.let { appendLine("external=$it") }
        opening?.let { appendLine("opening=${clean(it.eco)}|${clean(it.name)}") }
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
        private const val VERSION = "game-v2"
        private const val VERSION_1 = "game-v1"

        /** Games against Stockfish, whose strength is [opponentElo]. */
        private val ENGINE_KINDS = setOf(GameKind.STOCKFISH, GameKind.JOURNEY, GameKind.LESSON)

        /**
         * A game brought back from a chess site, for the history; null if its result is not
         * known. Its analysis is to make; [counted]: its mistakes already went to the reviews.
         */
        fun fromSite(game: AnalysableGame, kind: GameKind, finishedAt: Long, counted: Boolean = false): GameRecord? {
            val result = game.result ?: return null
            val opponentElo = if (game.playerSide == Side.WHITE) game.blackElo else game.whiteElo
            return GameRecord(
                finishedAt = finishedAt,
                playerSide = game.playerSide,
                opponentElo = opponentElo ?: 0,
                result = result,
                moves = game.moves,
                startFen = game.startFen,
                accuracy = null,
                rated = false,
                analysed = false,
                kind = kind,
                whiteName = game.white,
                blackName = game.black,
                whiteElo = game.whiteElo,
                blackElo = game.blackElo,
                timeControl = game.timeControl,
                externalId = game.key,
                counted = counted,
            )
        }

        /** Reads a saved game back; null if it is unreadable. */
        fun decode(text: String?): GameRecord? {
            if (text.isNullOrBlank()) return null
            val lines = text.lines()
            val version = lines.firstOrNull()
            if (version != VERSION && version != VERSION_1) return null
            val values = lines.drop(1).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            return runCatching {
                val (outcome, reason) = values.getValue("result").split(':')
                // Games saved before the analysis moved to the end of the game were judged move by move.
                val judged = values["analysed"] != "0"
                // Games saved by the first format were judged on the player's side only: their
                // report analyses them again, both sides, without counting them twice.
                val analysed = judged && version == VERSION
                GameRecord(
                    finishedAt = values.getValue("at").toLong(),
                    playerSide = if (values.getValue("side") == "w") Side.WHITE else Side.BLACK,
                    opponentElo = values.getValue("elo").toInt(),
                    result = GameResult(Outcome.valueOf(outcome), EndReason.valueOf(reason)),
                    moves = values["moves"].orEmpty().split(' ').filter { it.isNotBlank() }.map(Move::fromUci),
                    startFen = values["fen"]?.takeIf { it.isNotBlank() },
                    accuracy = values["accuracy"]?.toDoubleOrNull(),
                    rated = values["rated"] != "0",
                    notes = if (analysed) values["notes"].orEmpty().split(',').filter { it.isNotBlank() }.mapNotNull(::decodeNote).toMap() else emptyMap(),
                    analysed = analysed,
                    kind = GameKind.fromKey(values["kind"]),
                    whiteName = values["white"]?.takeIf { it.isNotBlank() },
                    blackName = values["black"]?.takeIf { it.isNotBlank() },
                    whiteElo = values["whiteElo"]?.toIntOrNull(),
                    blackElo = values["blackElo"]?.toIntOrNull(),
                    timeControl = TimeControl.parse(values["clock"]),
                    stageId = values["stage"]?.takeIf { it.isNotBlank() },
                    externalId = values["external"]?.takeIf { it.isNotBlank() },
                    opponentAccuracy = values["accuracy2"]?.toDoubleOrNull(),
                    opening = values["opening"]?.split('|', limit = 2)?.takeIf { it.size == 2 }?.let { Opening(it[0], it[1]) },
                    counted = values["counted"]?.let { it == "1" } ?: judged,
                    analysedAt = values["analysedAt"]?.toLongOrNull(),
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

        /** Names and openings go on one line each: no line breaks. */
        private fun clean(text: String): String = text.replace('\n', ' ').replace('\r', ' ').replace('|', '/')

        private fun format(value: Double) = String.format(Locale.ROOT, "%.2f", value)
    }
}

/** A turning point of a game: a brilliant or great move, a mistake, a miss or a blunder. */
data class KeyMoment(
    val ply: Int,
    val quality: MoveQuality,
    /** Change in the mover's winning chances caused by the move (percentage points), when known. */
    val swing: Double? = null,
)

/** What the post-game report shows, computed from the stored judgements (no engine). */
object GameReport {
    /** Qualities that make a key moment. */
    val KEY_QUALITIES = setOf(MoveQuality.BRILLIANT, MoveQuality.GREAT, MoveQuality.MISTAKE, MoveQuality.MISS, MoveQuality.BLUNDER)

    /** The sides whose turning points the review walks through: the player's, both on the free board. */
    fun keySides(record: GameRecord): Set<Side> = if (record.bothSidesMine) Side.entries.toSet() else setOf(record.playerSide)

    /** Number of moves of each quality played by [side] (the player by default), best first. */
    fun counts(record: GameRecord, side: Side = record.playerSide): Map<MoveQuality, Int> {
        val found = record.notes.filterKeys { it < record.moves.size && record.sideOf(it) == side }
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

    /** White's winning chances along the game, as the evaluation graph draws them. */
    fun whiteCurve(record: GameRecord): List<Pair<Int, Double>> =
        winCurve(record).map { (ply, win) -> ply to if (record.playerSide == Side.WHITE) win else 100.0 - win }

    /**
     * The turning points of [sides], in game order: brilliant and great moves, mistakes,
     * misses and blunders. If there are more than [max], the heaviest are kept (blunders,
     * then brilliant moves, then the biggest swings).
     */
    fun keyMoments(record: GameRecord, max: Int = 6, sides: Set<Side> = keySides(record)): List<KeyMoment> {
        val curve = winCurve(record)
        val moments = record.notes.entries
            .filter { (ply, note) -> ply < record.moves.size && record.sideOf(ply) in sides && note.quality in KEY_QUALITIES }
            .map { (ply, note) ->
                val swing = swing(curve, ply)?.let { if (record.isPlayerMove(ply)) it else -it }
                KeyMoment(ply, note.quality!!, swing)
            }
        if (moments.size <= max) return moments.sortedBy { it.ply }
        val weight = mapOf(
            MoveQuality.BLUNDER to 0,
            MoveQuality.BRILLIANT to 1,
            MoveQuality.MISS to 2,
            MoveQuality.MISTAKE to 2,
            MoveQuality.GREAT to 3,
        )
        return moments
            .sortedWith(compareBy<KeyMoment>({ weight[it.quality] ?: 4 }, { -(it.swing?.let(Math::abs) ?: 0.0) }, { it.ply }))
            .take(max)
            .sortedBy { it.ply }
    }

    /**
     * The coach's words on move [ply], rebuilt from the stored analysis ([positions] as
     * [GameRecord.positions] gives them); null if the move was not judged. The player's
     * moves are spoken to them; the opponent's, and both sides' on the free board, are
     * described by colour.
     */
    fun explanation(record: GameRecord, positions: List<Position>, ply: Int, language: Language): List<TextPart>? {
        if (ply !in record.moves.indices || ply + 1 >= positions.size) return null
        val note = record.notes[ply] ?: return null
        val quality = note.quality ?: return null
        val played = record.moves[ply]
        val mine = record.isPlayerMove(ply)
        // Stored evaluations are the player's; the judgement wants the mover's.
        fun moverView(score: Score) = if (mine) score else score.negate()
        val scoreAfter = moverView(note.eval ?: Score.Centipawns(0))
        // The evaluation before the move is the one after the previous move.
        val scoreBefore = record.notes[ply - 1]?.eval?.let(::moverView) ?: scoreAfter
        val judgement = MoveJudgement(
            played = played,
            quality = quality,
            winBefore = scoreBefore.winPercent(),
            winAfter = scoreAfter.winPercent(),
            bestMove = note.best ?: played.takeIf { quality == MoveQuality.BEST || quality == MoveQuality.BRILLIANT || quality == MoveQuality.GREAT },
            refutation = note.refutation,
            scoreAfter = scoreAfter,
        )
        val about = if (mine && !record.bothSidesMine) null else record.sideOf(ply)
        return CoachText.explain(positions[ply], positions[ply + 1], judgement, language, about)
    }

    /** Winning chances after [ply] minus those after the previous known ply, for the player. */
    private fun swing(curve: List<Pair<Int, Double>>, ply: Int): Double? {
        val after = curve.firstOrNull { it.first == ply }?.second ?: return null
        val before = curve.lastOrNull { it.first < ply }?.second ?: return null
        return after - before
    }
}
