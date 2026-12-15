package dev.novanest.verso.domain

object TextMetrics {
    const val MIN_USEFUL_WORDS = 40
    const val MAX_PASSAGE_WORDS = 700

    fun wordCount(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }
}
