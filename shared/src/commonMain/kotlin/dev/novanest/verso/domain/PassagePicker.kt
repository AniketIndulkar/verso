package dev.novanest.verso.domain

/**
 * Splits long captures into excerpt sections of at most [TextMetrics.MAX_PASSAGE_WORDS]
 * words, preferring paragraph boundaries. [pick] auto-selects the strongest
 * section with a local heuristic. Previous/Next walk the section list.
 *
 * Optional AI ranking of sections stays on [dev.novanest.verso.ai.ComprehensionAi.pickPassage].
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

    fun pick(text: String, preferredIndex: Int? = null): Sections {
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
        val autoIndex = bestSectionIndex(sections)
        val chosen = preferredIndex ?: autoIndex
        return Sections(sections = sections, selectedIndex = 0).withIndex(chosen)
    }

    fun bestSectionIndex(sections: List<String>): Int {
        if (sections.isEmpty()) return 0
        var best = 0
        var bestScore = Int.MIN_VALUE
        sections.forEachIndexed { index, section ->
            val score = sectionScore(section)
            if (score > bestScore) {
                bestScore = score
                best = index
            }
        }
        return best
    }

    fun sectionScore(text: String): Int {
        val trimmed = text.trim()
        val words = TextMetrics.wordCount(trimmed)
        if (words == 0) return Int.MIN_VALUE / 4

        val sentences = sentenceCount(trimmed)
        val paragraphs = trimmed.split(Regex("\\n\\s*\\n+")).count { it.isNotBlank() }.coerceAtLeast(1)

        var score = 0
        score += when {
            words < TextMetrics.MIN_USEFUL_WORDS -> words
            words <= 450 -> 80 + words.coerceAtMost(280)
            else -> 80 + 280 - ((words - 450) / 4)
        }
        score += sentences * 12
        score += paragraphs.coerceAtMost(6) * 4

        val last = trimmed.last()
        if (last == '.' || last == '!' || last == '?' || last == '"' || last == '\u201D' || last == '\'') {
            score += 8
        }

        if (words < 20 && sentences == 0) score -= 40

        val letters = trimmed.filter { it.isLetter() }
        if (letters.isNotEmpty() && letters.all { it.isUpperCase() } && words < 30) {
            score -= 30
        }

        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val fragmentLines = trimmed.lineSequence().count { line ->
            val lineWords = TextMetrics.wordCount(line)
            lineWords in 1..6 && line.none { it == '.' || it == '!' || it == '?' }
        }
        if (tokens.isNotEmpty() && fragmentLines >= 4 && sentences == 0) {
            score -= 25
        }
        return score
    }

    private fun sentenceCount(text: String): Int {
        return Regex("[^.!?]+[.!?]+").findAll(text).count { match ->
            TextMetrics.wordCount(match.value) >= 4
        }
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
