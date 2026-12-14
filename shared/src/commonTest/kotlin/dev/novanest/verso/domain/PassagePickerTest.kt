package dev.novanest.verso.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PassagePickerTest {
    @Test
    fun shortTextIsSingleSection() {
        val text = "One two three four five."
        val sections = PassagePicker.pick(text)
        assertEquals(1, sections.total)
        assertEquals(text, sections.selected)
        assertFalse(sections.hasPrevious)
        assertFalse(sections.hasNext)
    }

    @Test
    fun longTextSplitsAtParagraphBoundariesUnder700Words() {
        val paragraph = (1..80).joinToString(" ") { "word$it" }
        val text = (1..12).joinToString("\n\n") { paragraph }
        assertTrue(TextMetrics.wordCount(text) > TextMetrics.MAX_PASSAGE_WORDS)

        val sections = PassagePicker.pick(text)
        assertTrue(sections.total > 1)
        sections.sections.forEach { section ->
            assertTrue(
                TextMetrics.wordCount(section) <= TextMetrics.MAX_PASSAGE_WORDS,
                "section had ${TextMetrics.wordCount(section)} words",
            )
        }
        assertTrue(sections.hasNext)
        val next = sections.next()
        assertEquals(1, next.selectedIndex)
        assertTrue(next.hasPrevious)
    }

    @Test
    fun previousAndNextStayInRange() {
        val paragraph = (1..100).joinToString(" ") { "w$it" }
        val text = (1..10).joinToString("\n\n") { paragraph }
        var sections = PassagePicker.pick(text)
        repeat(sections.total + 3) {
            sections = sections.next()
        }
        assertEquals(sections.total - 1, sections.selectedIndex)
        repeat(sections.total + 3) {
            sections = sections.previous()
        }
        assertEquals(0, sections.selectedIndex)
    }
}

class TextMetricsTest {
    @Test
    fun countsWordsOnWhitespace() {
        assertEquals(0, TextMetrics.wordCount("   "))
        assertEquals(3, TextMetrics.wordCount("  alpha  beta\ngamma  "))
    }
}
