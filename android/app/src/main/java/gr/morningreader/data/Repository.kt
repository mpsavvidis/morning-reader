package gr.morningreader.data

import android.content.Context
import androidx.room.Room
import gr.morningreader.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

class Repository(private val context: Context) {
    private val dao = Room.databaseBuilder(context, AppDatabase::class.java, "reader.db").build().entries()
    private val prefs = context.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val cachedFeed = File(context.filesDir, "articles.json")
    private val mutex = Mutex()

    val entries = dao.observe()

    val lastSuccess: Instant?
        get() = prefs.getLong("lastSuccess", 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    /** Διεύθυνση του articles.json στο GitHub. Κενή = χρησιμοποιείται το αντίγραφο μέσα στο APK. */
    var feedUrl: String
        get() = prefs.getString("feedUrl", null) ?: BuildConfig.FEED_URL
        set(value) = prefs.edit().putString("feedUrl", value.trim()).apply()

    /** Πρώτη εκκίνηση: δείχνει αμέσως το αντίγραφο του APK, πριν απαντήσει το δίκτυο. */
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        mutex.withLock { if (dao.all().isEmpty()) store(bundledFeed(), emptyMap()) }
    }

    /** Αποτυχία μίας πηγής δεν εμποδίζει τις άλλες· κρατιέται το προηγούμενο άρθρο της. */
    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val errors = mutableListOf<String>()
                val feed = loadFeed(errors)
                val news = feed.sources.filter { it.news != null }.associate { it.id to fetchNews(it, errors) }
                store(feed, news)
                if (errors.isEmpty()) {
                    prefs.edit().putLong("lastSuccess", System.currentTimeMillis()).apply()
                    Result.success(Unit)
                } else {
                    Result.failure(IOException(errors.joinToString(" · ")))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun bundledFeed() =
        FeedParser.parse(context.assets.open("articles.json").bufferedReader().use { it.readText() })

    private fun loadFeed(errors: MutableList<String>): Feed {
        if (feedUrl.isBlank()) return bundledFeed()
        try {
            val text = download(feedUrl)
            return FeedParser.parse(text).also { cachedFeed.writeText(text) }
        } catch (e: Exception) {
            errors += "GitHub: ${e.message}"
        }
        return if (cachedFeed.exists()) FeedParser.parse(cachedFeed.readText()) else bundledFeed()
    }

    private suspend fun fetchNews(source: Source, errors: MutableList<String>): Map<String, Article> = coroutineScope {
        val query = source.news!!
        val limit = Semaphore(3)
        val results = source.authors.filter { it.page == null }.map { author ->
            async {
                limit.withPermit {
                    author.name to runCatching { GoogleNews.parse(download(GoogleNews.url(query, author.name))) }
                }
            }
        }.awaitAll()
        val failed = results.count { it.second.isFailure }
        if (failed > 0) errors += "${source.name}: $failed από ${results.size} απέτυχαν"
        GoogleNews.pick(query, results.associate { (name, result) -> name to result.getOrDefault(emptyList()) })
    }

    private suspend fun store(feed: Feed, news: Map<String, Map<String, Article>>) {
        val old = dao.all().associateBy { it.sourceId to it.author }
        val now = System.currentTimeMillis()
        val rows = feed.sources.flatMap { source -> source.authors.map { source to it } }
        dao.replace(rows.mapIndexed { i, (source, author) ->
            val previous = old[source.id to author.name]
            val fresh = if (source.news == null) author.article else news[source.id]?.get(author.name)
            Entry(
                sourceId = source.id,
                author = author.name,
                position = i,
                sourceName = source.name,
                home = source.home,
                page = author.page,
                viaGoogleNews = source.news != null,
                title = fresh?.title ?: previous?.title,
                url = fresh?.url ?: previous?.url,
                publishedAt = if (fresh != null) fresh.publishedAt else previous?.publishedAt,
                collectedAt = when {
                    source.news == null -> feed.generatedAt.toEpochMilli()
                    news[source.id].isNullOrEmpty() -> previous?.collectedAt ?: 0
                    else -> now
                },
            )
        })
    }

    private fun download(url: String): String {
        if (!url.startsWith("https://")) throw IOException("η διεύθυνση πρέπει να ξεκινά με https://")
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.useCaches = false
            if (connection.responseCode != 200) throw IOException("απάντηση ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
