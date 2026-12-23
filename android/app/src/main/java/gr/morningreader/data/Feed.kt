package gr.morningreader.data

import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime

data class Feed(val generatedAt: Instant, val sources: List<Source>)

data class Source(
    val id: String,
    val name: String,
    val home: String,
    /** Αν υπάρχει, τα άρθρα τα βρίσκει το κινητό μέσω Google News. */
    val news: NewsQuery?,
    val authors: List<Author>,
)

data class NewsQuery(val site: String, val midnightOnly: Boolean)

/** [page]: σελίδα που ανοίγει όταν δεν μπορεί να βρεθεί με βεβαιότητα το άρθρο. */
data class Author(val name: String, val page: String?, val article: Article?)

data class Article(val title: String, val url: String, val publishedAt: Long?)

/** Διαβάζει το articles.json που παράγει ο scraper. */
object FeedParser {
    fun parse(text: String): Feed {
        val root = JSONObject(text)
        val sources = root.getJSONArray("sources").objects().map { source ->
            Source(
                id = source.getString("id"),
                name = source.getString("name"),
                home = source.getString("home"),
                news = source.optJSONObject("news")
                    ?.let { NewsQuery(it.getString("site"), it.optBoolean("midnightOnly")) },
                authors = source.getJSONArray("authors").objects().map { author ->
                    Author(
                        name = author.getString("name"),
                        page = author.optString("page").takeIf(::isHttps),
                        article = author.optJSONObject("article")?.let(::article),
                    )
                },
            )
        }
        require(sources.any { it.authors.isNotEmpty() }) { "Κενό αρχείο δεδομένων" }
        return Feed(OffsetDateTime.parse(root.getString("generatedAt")).toInstant(), sources)
    }

    private fun article(json: JSONObject): Article? {
        val url = json.getString("url").takeIf(::isHttps) ?: return null
        val date = runCatching { OffsetDateTime.parse(json.optString("publishedAt")).toInstant().toEpochMilli() }
        return Article(json.getString("title"), url, date.getOrNull())
    }

    /** Τα URL ανοίγουν σε WebView που έχει τα cookies σύνδεσης, άρα μόνο https. */
    private fun isHttps(url: String) = url.startsWith("https://")

    private fun org.json.JSONArray.objects() = (0 until length()).map(::getJSONObject)
}
