package dev.novanest.verso.domain

/**
 * Splits long captures into excerpt sections of at most [TextMetrics.MAX_PASSAGE_WORDS]
 * words, preferring paragraph boundaries. Previous/Next walk the section list.
 */
object PassagePicker {
    data class Sections(
        val sections: List<String>,
        val selectedIndex: Int = 0,
    ) {
        val selected: String get() = sections[selectedIndex.coerceIn(0, sections.lastIndex)]

        fun withIndex(index: Int): Sections {
            if (sections.isEmpty()) return this
            return copy(selectedIndex = index.coerceIn(0, sections.lastIndex))
        }

        fun previous(): Sections = withIndex(selectedIndex - 1)

        fun next(): Sections = withIndex(selectedIndex + 1)

        val hasPrevious: Boolean get() = selectedIndex > 0
        val hasNext: Boolean get() = selectedIndex < sections.lastIndex
        val total: Int get() = sections.size
    }

    fun pick(text: String, preferredIndex: Int = 0): Sections {
        val normalized = text.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) {
            return Sections(sections = listOf(""), selectedIndex = 0)
        }
        val totalWords = TextMetrics.wordCount(normalized)
        if (totalWords <= TextMetrics.MAX_PASSAGE_WORDS) {
            return Sections(sections = listOf(normalized), selectedIndex = 0)
        }
        val paragraphs = splitParagraphs(normalized)
        val sections = packParagraphs(paragraphs, TextMetrics.MAX_PASSAGE_WORDS)
        return Sections(sections = sections, selectedIndex = 0).withIndex(preferredIndex)
    }

    private fun splitParagraphs(text: String): List<String> {
        val byBlank = text.split(Regex("\\n\\s*\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (byBlank.size > 1) return byBlank
        val byLine = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (byLine.size > 1) return byLine
        return listOf(text)
    }

    private fun packParagraphs(paragraphs: List<String>, maxWords: Int): List<String> {
        val sections = mutableListOf<String>()
        val current = StringBuilder()
        var currentWords = 0

        fun flush() {
            if (current.isNotEmpty()) {
                sections += current.toString().trim()
                current.clear()
                currentWords = 0
            }
        }

        for (paragraph in paragraphs) {
            val words = TextMetrics.wordCount(paragraph)
            if (words > maxWords) {
                flush()
                sections += takeWords(paragraph, maxWords)
                val remainder = dropWords(paragraph, maxWords)
                if (remainder.isNotBlank()) {
                    // Recursively pack leftover of an oversized paragraph by hard word windows.
                    var rest = remainder
                    while (TextMetrics.wordCount(rest) > maxWords) {
                        sections += takeWords(rest, maxWords)
                        rest = dropWords(rest, maxWords)
                    }
                    if (rest.isNotBlank()) {
                        current.append(rest)
                        currentWords = TextMetrics.wordCount(rest)
                    }
                }
                continue
            }
            if (currentWords > 0 && currentWords + words > maxWords) {
                flush()
            }
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(paragraph)
            currentWords += words
        }
        flush()
        return sections.ifEmpty { listOf(paragraphs.joinToString("\n\n")) }
    }

    private fun takeWords(text: String, maxWords: Int): String {
        val parts = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return parts.take(maxWords).joinToString(" ")
    }

    private fun dropWords(text: String, count: Int): String {
        val parts = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return parts.drop(count).joinToString(" ")
    }
}
