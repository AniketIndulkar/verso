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
            assertTrue(section.isNotBlank())
        }
        val fromStart = sections.withIndex(0)
        assertTrue(fromStart.hasNext)
        val next = fromStart.next()
        assertEquals(1, next.selectedIndex)
        assertTrue(next.hasPrevious)
    }

    @Test
    fun previousAndNextStayInRange() {
        val paragraph = (1..100).joinToString(" ") { "w$it" }
        val text = (1..10).joinToString("\n\n") { paragraph }
        var sections = PassagePicker.pick(text).withIndex(0)
        repeat(sections.total + 3) {
            sections = sections.next()
        }
        assertEquals(sections.total - 1, sections.selectedIndex)
        repeat(sections.total + 3) {
            sections = sections.previous()
        }
        assertEquals(0, sections.selectedIndex)
    }

    @Test
    fun heuristicPicksCompleteProseOverWordFragments() {
        val fragments = (1..750).joinToString(" ") { "frag$it" }
        val prose = (1..12).joinToString(" ") { index ->
            "This complete sentence explains idea $index with enough words to read as prose."
        }
        val text = "$fragments\n\n$prose"
        assertTrue(TextMetrics.wordCount(text) > TextMetrics.MAX_PASSAGE_WORDS)

        val picked = PassagePicker.pick(text)
        assertTrue(picked.total > 1)
        assertTrue(
            picked.selected.contains("complete sentence"),
            "expected prose section, got: ${picked.selected.take(80)}",
        )
        assertTrue(TextMetrics.wordCount(picked.selected) <= TextMetrics.MAX_PASSAGE_WORDS)
        assertTrue(picked.selectedIndex > 0)
        assertTrue(picked.hasPrevious)
    }

    @Test
    fun preferredIndexOverridesHeuristic() {
        val fragments = (1..750).joinToString(" ") { "frag$it" }
        val prose = (1..12).joinToString(" ") { index ->
            "This complete sentence explains idea $index with enough words to read as prose."
        }
        val picked = PassagePicker.pick("$fragments\n\n$prose", preferredIndex = 0)
        assertEquals(0, picked.selectedIndex)
        assertFalse(picked.selected.contains("complete sentence"))
    }

    @Test
    fun excerptNeverExceedsSevenHundredWords() {
        val text = (1..40).joinToString("\n\n") { para ->
            (1..60).joinToString(" ") { "token${para}x$it" } + "."
        }
        val picked = PassagePicker.pick(text)
        assertTrue(TextMetrics.wordCount(text) > TextMetrics.MAX_PASSAGE_WORDS)
        picked.sections.forEach { section ->
            assertTrue(TextMetrics.wordCount(section) <= TextMetrics.MAX_PASSAGE_WORDS)
        }
        assertTrue(TextMetrics.wordCount(picked.selected) <= TextMetrics.MAX_PASSAGE_WORDS)
    }
}

class TextMetricsTest {
    @Test
    fun countsWordsOnWhitespace() {
        assertEquals(0, TextMetrics.wordCount("   "))
        assertEquals(3, TextMetrics.wordCount("  alpha  beta\ngamma  "))
    }
}
