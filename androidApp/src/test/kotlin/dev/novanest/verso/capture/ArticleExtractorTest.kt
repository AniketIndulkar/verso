package dev.novanest.verso.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleExtractorTest {
    private val extractor = ArticleExtractor()

    @Test
    fun looksLikeUrlRequiresHttpWithoutWhitespace() {
        assertTrue(ArticleExtractor.looksLikeUrl("https://example.com/a"))
        assertFalse(ArticleExtractor.looksLikeUrl("example.com"))
        assertFalse(ArticleExtractor.looksLikeUrl("https://example.com/a and more"))
    }

    @Test
    fun parseHtmlPrefersArticleElement() {
        val html = """
            <html><head><title>Peat note</title></head>
            <body>
              <nav>Ignore me</nav>
              <article><p>One two three four five six.</p></article>
              <footer>Also ignore</footer>
            </body></html>
        """.trimIndent()
        val article = extractor.parseHtml(html, "https://example.com/peat")
        assertEquals("Peat note", article.title)
        assertTrue(article.text.contains("One two three"))
        assertFalse(article.text.contains("Ignore me"))
    }
}
