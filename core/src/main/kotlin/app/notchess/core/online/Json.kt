package app.notchess.core.online

/** The JSON text could not be read. */
class JsonException(message: String) : Exception(message)

/**
 * A tiny JSON reader, enough for the chess.com and Lichess answers: objects become
 * `Map<String, Any?>`, arrays `List<Any?>`, numbers [Long] (or [Double] when they have a
 * fraction or an exponent), and `true`/`false`/`null` their Kotlin values.
 */
object Json {
    fun parse(text: String): Any? {
        val reader = JsonReader(text)
        reader.skipSpaces()
        val value = reader.value()
        reader.skipSpaces()
        if (!reader.atEnd) throw JsonException("Unexpected text at ${reader.pos}")
        return value
    }

    /** The JSON object in [text], or null if [text] is not a JSON object. */
    fun parseObject(text: String): Map<String, Any?>? = try {
        parse(text).asObject()
    } catch (e: JsonException) {
        null
    }
}

@Suppress("UNCHECKED_CAST")
fun Any?.asObject(): Map<String, Any?>? = this as? Map<String, Any?>

fun Map<String, Any?>.string(key: String): String? = this[key] as? String

fun Map<String, Any?>.long(key: String): Long? = (this[key] as? Number)?.toLong()

fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()

fun Map<String, Any?>.bool(key: String): Boolean? = this[key] as? Boolean

fun Map<String, Any?>.obj(key: String): Map<String, Any?>? = this[key].asObject()

fun Map<String, Any?>.array(key: String): List<Any?>? = this[key] as? List<Any?>

private class JsonReader(private val s: String) {
    var pos = 0

    val atEnd: Boolean get() = pos >= s.length

    fun skipSpaces() {
        while (pos < s.length && s[pos].isWhitespace()) pos++
    }

    fun value(): Any? {
        skipSpaces()
        if (atEnd) throw JsonException("Unexpected end")
        return when (val c = s[pos]) {
            '{' -> objectValue()
            '[' -> arrayValue()
            '"' -> stringValue()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", null)
            else -> if (c == '-' || c.isDigit()) numberValue() else throw JsonException("Unexpected '$c' at $pos")
        }
    }

    private fun objectValue(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        pos++
        skipSpaces()
        if (peek() == '}') {
            pos++
            return map
        }
        while (true) {
            skipSpaces()
            if (peek() != '"') throw JsonException("Expected a key at $pos")
            val key = stringValue()
            skipSpaces()
            expect(':')
            map[key] = value()
            skipSpaces()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw JsonException("Expected ',' or '}' at $pos")
            }
        }
    }

    private fun arrayValue(): List<Any?> {
        val list = ArrayList<Any?>()
        pos++
        skipSpaces()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(value())
            skipSpaces()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw JsonException("Expected ',' or ']' at $pos")
            }
        }
    }

    private fun stringValue(): String {
        expect('"')
        val sb = StringBuilder()
        while (true) {
            if (atEnd) throw JsonException("Unterminated string")
            val c = s[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (atEnd) throw JsonException("Unterminated string")
                    when (val e = s[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > s.length) throw JsonException("Bad unicode escape at $pos")
                            val code = s.substring(pos, pos + 4).toIntOrNull(16) ?: throw JsonException("Bad unicode escape at $pos")
                            sb.append(code.toChar())
                            pos += 4
                        }
                        else -> throw JsonException("Bad escape '\\$e' at $pos")
                    }
                }
                else -> sb.append(c)
            }
        }
    }

    private fun numberValue(): Number {
        val start = pos
        if (peek() == '-') pos++
        while (pos < s.length && (s[pos].isDigit() || s[pos] in ".eE+-")) pos++
        val text = s.substring(start, pos)
        val isInteger = text.none { it == '.' || it == 'e' || it == 'E' }
        return (if (isInteger) text.toLongOrNull() ?: text.toDoubleOrNull() else text.toDoubleOrNull())
            ?: throw JsonException("Bad number '$text' at $start")
    }

    private fun literal(word: String, value: Any?): Any? {
        if (!s.startsWith(word, pos)) throw JsonException("Unexpected text at $pos")
        pos += word.length
        return value
    }

    private fun peek(): Char? = if (atEnd) null else s[pos]

    private fun expect(c: Char) {
        if (peek() != c) throw JsonException("Expected '$c' at $pos")
        pos++
    }
}
