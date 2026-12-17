package app.notchess.core.pgn

import app.notchess.core.Game
import app.notchess.core.Move
import app.notchess.core.Notation
import app.notchess.core.Position

/** A game read from a PGN text: its tags and its main line, already checked move by move. */
data class PgnGame(
    val tags: Map<String, String>,
    /** The moves of the main line, from [startPosition]. */
    val moves: List<Move>,
    /** The same moves as written in the PGN (without move numbers or annotations). */
    val sans: List<String>,
    /** "1-0", "0-1", "1/2-1/2", or "*" for a game in progress or without result. */
    val result: String,
    /** False if a move could not be read: [moves] stops just before it. */
    val complete: Boolean,
) {
    operator fun get(tag: String): String? = tags[tag]

    /** The "FEN" tag, for a game that does not start from the initial position. */
    val startFen: String? get() = tags["FEN"]?.takeIf { it.isNotBlank() }

    val startPosition: Position get() = startFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START

    val isFinished: Boolean get() = result != "*"

    /** The game replayed move by move. */
    fun toGame(): Game = Game(startPosition).also { game -> moves.forEach { game.play(it) } }
}

/**
 * Reads PGN files with any number of games: tags, the main line in English SAN, comments
 * (`{...}` and `;`), NAGs (`$1`), annotations (`!?`) and results. Variations are skipped.
 */
object Pgn {
    private val RESULTS = setOf("1-0", "0-1", "1/2-1/2", "½-½", "*")
    private val MOVE_NUMBER = Regex("^\\d+\\.*")

    fun parseAll(text: String): List<PgnGame> {
        val games = ArrayList<PgnGame>()
        var builder = Builder()
        var i = 0
        var depth = 0
        var lineStart = true
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (c == '\n') {
                lineStart = true
                i++
                continue
            }
            if (c.isWhitespace()) {
                i++
                continue
            }
            val atLineStart = lineStart
            lineStart = false
            when {
                // Escape line: ignored.
                c == '%' && atLineStart -> i = text.indexOf('\n', i).let { if (it < 0) n else it }
                c == '{' -> i = text.indexOf('}', i + 1).let { if (it < 0) n else it + 1 }
                c == ';' -> i = text.indexOf('\n', i).let { if (it < 0) n else it }
                c == '(' -> {
                    depth++
                    i++
                }
                c == ')' -> {
                    if (depth > 0) depth--
                    i++
                }
                c == '[' && depth == 0 -> {
                    // Tags after moves: a new game begins.
                    if (builder.hasMovetext) {
                        builder.build()?.let(games::add)
                        builder = Builder()
                    }
                    i = readTag(text, i + 1, builder)
                }
                else -> {
                    var end = i
                    while (end < n && !text[end].isWhitespace() && text[end] !in "{}();[") end++
                    if (end == i) end = i + 1
                    val token = text.substring(i, end)
                    i = end
                    if (depth > 0) continue
                    if (token in RESULTS) {
                        builder.result = if (token == "½-½") "1/2-1/2" else token
                        builder.build()?.let(games::add)
                        builder = Builder()
                        continue
                    }
                    if (token.startsWith("$")) continue
                    val san = token.replace(MOVE_NUMBER, "").trimStart('.')
                    if (san.isEmpty() || san.all { it in "!?" } || san == "e.p.") continue
                    builder.addSan(san)
                }
            }
        }
        builder.build()?.let(games::add)
        return games
    }

    /** Reads `Name "value"]` from [start]; returns the index after the closing bracket. */
    private fun readTag(text: String, start: Int, builder: Builder): Int {
        var i = start
        val n = text.length
        while (i < n && text[i].isWhitespace()) i++
        val nameStart = i
        while (i < n && !text[i].isWhitespace() && text[i] != '"' && text[i] != ']') i++
        val name = text.substring(nameStart, i)
        while (i < n && text[i] != '"' && text[i] != ']') i++
        val value = StringBuilder()
        if (i < n && text[i] == '"') {
            i++
            while (i < n && text[i] != '"') {
                if (text[i] == '\\' && i + 1 < n) i++
                value.append(text[i])
                i++
            }
            i++
        }
        while (i < n && text[i] != ']' && text[i] != '\n') i++
        if (i < n && text[i] == ']') i++
        if (name.isNotEmpty()) builder.tags[name] = value.toString()
        return i
    }

    private class Builder {
        val tags = LinkedHashMap<String, String>()
        val moves = ArrayList<Move>()
        val sans = ArrayList<String>()
        var result = "*"
        var complete = true
        var hasMovetext = false
        private var position: Position? = null

        fun addSan(san: String) {
            hasMovetext = true
            if (!complete) return
            val current = position ?: startPosition()?.also { position = it }
            val move = current?.parseSan(san, Notation.ENGLISH)
            if (current == null || move == null) {
                complete = false
                return
            }
            moves.add(move)
            sans.add(san.trimEnd('!', '?'))
            position = current.play(move)
        }

        private fun startPosition(): Position? {
            val fen = tags["FEN"]?.takeIf { it.isNotBlank() } ?: return Position.START
            return runCatching { Position.fromFen(fen) }.getOrNull()
        }

        fun build(): PgnGame? {
            if (tags.isEmpty() && !hasMovetext && result == "*") return null
            return PgnGame(tags.toMap(), moves.toList(), sans.toList(), result, complete)
        }
    }
}
