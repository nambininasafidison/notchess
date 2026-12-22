package app.notchess.core

/**
 * Language of everything the player reads. English is the default; the player can
 * switch to French in the settings. Code stays in English either way.
 */
enum class Language(
    /** ISO 639-1 code, as stored in the settings. */
    val code: String,
    /** Name of the language, written in that language. */
    val nativeName: String,
    /** Piece letters used to write moves (Nf3 / Cf3). */
    val notation: Notation,
) {
    ENGLISH("en", "English", Notation.ENGLISH),
    FRENCH("fr", "Français", Notation.FRENCH),
    ;

    /** The text for this language. */
    fun pick(english: String, french: String): String = if (this == FRENCH) frenchSpacing(french) else english

    /** Groups thousands: "1,559" in English, "1 559" (no-break space) in French. */
    fun formatNumber(value: Int): String {
        val digits = kotlin.math.abs(value).toString()
        // Regular no-break space in French: the Unbounded font has no thin space.
        // English writes ratings as "1275": commas only from five digits on.
        val separator = if (this == FRENCH) "\u00A0" else ","
        val grouped = if (this == ENGLISH && digits.length <= 4) {
            digits
        } else {
            digits.reversed().chunked(3).joinToString(separator).reversed()
        }
        return if (value < 0) "−$grouped" else grouped
    }

    /** A count of games: grouped up to a million, then short ("1.4M", "1,4 M"). */
    fun formatCount(value: Long): String {
        if (value < MILLION) return formatNumber(value.toInt())
        val tenths = (value * 10 + MILLION / 2) / MILLION
        val whole = formatNumber((tenths / 10).toInt())
        val short = if (tenths % 10 == 0L || tenths >= 1000) whole else whole + (if (this == FRENCH) "," else ".") + tenths % 10
        return if (this == FRENCH) "$short\u00A0M" else "${short}M"
    }

    /** The size of a file: "4.2 MB", "96 MB" in English, "4,2 Mo", "96 Mo" in French. */
    fun formatSize(bytes: Long): String {
        // Never "0.0": a file left to download has a size.
        val tenths = ((bytes + 50_000) / 100_000).coerceAtLeast(1)
        val number = if (tenths >= 100) "${(tenths + 5) / 10}" else "${tenths / 10}${if (this == FRENCH) "," else "."}${tenths % 10}"
        return if (this == FRENCH) "$number\u00A0Mo" else "$number\u00A0MB"
    }

    companion object {
        val DEFAULT = ENGLISH
        private const val MILLION = 1_000_000L

        /** The language stored under [code], or the default one. */
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}

/** A text written in every supported language. */
data class LocalizedText(val english: String, val french: String) {
    fun get(language: Language): String = language.pick(english, french)
}

/**
 * French puts a space before : ; ! ? and » and after «. It is made a no-break space
 * here, so a line never starts with the sign.
 */
fun frenchSpacing(text: String): String {
    if (' ' !in text) return text
    val out = StringBuilder(text.length)
    for (i in text.indices) {
        val c = text[i]
        val beforeSign = c == ' ' && i + 1 < text.length && text[i + 1] in ":;!?»"
        val afterQuote = c == ' ' && i > 0 && text[i - 1] == '«'
        out.append(if (beforeSign || afterQuote) '\u00A0' else c)
    }
    return out.toString()
}
