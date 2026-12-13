package dev.novanest.verso.domain

object QuoteVerifier {
    fun normalize(text: String): String {
        val straightened = buildString(text.length) {
            text.forEach { ch ->
                append(
                    when (ch) {
                        '\u2018', '\u2019', '\u201A', '\u2032' -> '\''
                        '\u201C', '\u201D', '\u201E', '\u2033' -> '"'
                        '\u00A0', '\u202F', '\u2007', '\t', '\n', '\r' -> ' '
                        '\u2013', '\u2014', '\u2212' -> '-'
                        else -> ch
                    },
                )
            }
        }
        return straightened.lowercase().replace(WHITESPACE, " ").trim()
    }

    fun isVerbatim(passage: String, quote: String): Boolean {
        val needle = normalize(quote)
        if (needle.isEmpty()) return false
        return normalize(passage).contains(needle)
    }

    fun wordCount(text: String): Int {
        val normalized = normalize(text)
        if (normalized.isEmpty()) return 0
        return normalized.split(' ').count { it.isNotEmpty() }
    }

    private val WHITESPACE = Regex("\\s+")
}
