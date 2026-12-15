package dev.novanest.verso.capture

import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit

data class ExtractedArticle(
    val title: String?,
    val text: String,
    val url: String,
)

class ArticleExtractor(
    private val client: OkHttpClient = defaultClient(),
) {
    fun extract(url: String): ExtractedArticle {
        val normalized = url.trim()
        require(normalized.startsWith("http://") || normalized.startsWith("https://")) {
            "Not an http(s) URL"
        }
        val request = Request.Builder()
            .url(normalized)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Could not fetch article (${response.code})")
            }
            val html = response.body?.string().orEmpty()
            return parseHtml(html, response.request.url.toString())
        }
    }

    fun parseHtml(html: String, url: String): ExtractedArticle {
        val doc = Jsoup.parse(html, url)
        doc.select("script, style, noscript, nav, footer, header, aside, form, iframe").remove()
        val title = doc.title().ifBlank {
            doc.selectFirst("meta[property=og:title]")?.attr("content")
        }?.takeIf { it.isNotBlank() }
        val root = doc.selectFirst("article")
            ?: doc.selectFirst("main")
            ?: doc.selectFirst("[role=main]")
            ?: doc.body()
        val text = root.text().trim()
        return ExtractedArticle(title = title, text = text, url = url)
    }

    companion object {
        private const val USER_AGENT = "Verso/0.1 (local; article extract)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        fun looksLikeUrl(text: String): Boolean {
            val trimmed = text.trim()
            if (!(trimmed.startsWith("http://") || trimmed.startsWith("https://"))) {
                return false
            }
            // Single-token URL shares should not contain spaces or newlines.
            return !trimmed.contains(Regex("\\s"))
        }
    }
}
