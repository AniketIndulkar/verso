package dev.novanest.verso.ai

/**
 * Live API transcripts arrive as growing fragments. Keep one live turn per speaker.
 */
object TranscriptMerger {
    fun apply(
        turns: List<TutorTranscriptTurn>,
        role: String,
        fragment: String,
    ): List<TutorTranscriptTurn> {
        val text = fragment.trim()
        if (text.isEmpty()) return turns
        val last = turns.lastOrNull()
        if (last != null && last.role == role && last.live) {
            val merged = mergeText(last.text, text)
            return turns.dropLast(1) + last.copy(text = merged, live = true)
        }
        val committed = turns.map { if (it.live) it.copy(live = false) else it }
        return committed + TutorTranscriptTurn(role = role, text = text, live = true)
    }

    fun commit(turns: List<TutorTranscriptTurn>): List<TutorTranscriptTurn> =
        turns.map { it.copy(live = false) }

    private fun mergeText(previous: String, incoming: String): String {
        if (incoming.startsWith(previous)) return incoming
        if (previous.endsWith(incoming)) return previous
        if (previous.contains(incoming)) return previous
        return "$previous $incoming".replace(Regex("\\s+"), " ").trim()
    }
}
