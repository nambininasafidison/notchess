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
    fun pick(english: String, french: String): String = if (this == FRENCH) french else english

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

    companion object {
        val DEFAULT = ENGLISH

        /** The language stored under [code], or the default one. */
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}

/** A text written in every supported language. */
data class LocalizedText(val english: String, val french: String) {
    fun get(language: Language): String = language.pick(english, french)
}
