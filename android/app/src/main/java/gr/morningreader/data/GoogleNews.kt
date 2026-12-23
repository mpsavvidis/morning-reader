package gr.morningreader.data

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Liberal (Cloudflare) και Καθημερινή. Το RSS του Google News επιτρέπεται για προσωπικό
 * αναγνώστη, γι' αυτό διαβάζεται στη συσκευή και δεν δημοσιεύεται στο repo.
 *
 * Το feed δεν γράφει ποιος υπογράφει· δείχνει άρθρα που περιέχουν το όνομα. Οι κανόνες
 * στο [pick] κόβουν τα περισσότερα άσχετα, αλλά λάθος απόδοση παραμένει πιθανή.
 */
object GoogleNews {
    private val athens = ZoneId.of("Europe/Athens")

    fun url(query: NewsQuery, author: String): String {
        val q = URLEncoder.encode("site:${query.site} \"$author\" when:60d", "UTF-8")
        return "https://news.google.com/rss/search?hl=el&gl=GR&ceid=GR:el&q=$q"
    }

    fun parse(xml: String): List<Article> {
        val items = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(xml.toByteArray())).getElementsByTagName("item")
        return (0 until items.length).mapNotNull { i ->
            val item = items.item(i) as Element
            fun text(tag: String) = item.getElementsByTagName(tag).item(0)?.textContent.orEmpty().trim()
            val date = runCatching {
                ZonedDateTime.parse(text("pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
            }.getOrNull()
            val link = text("link")
            if (date == null || !link.startsWith("https://news.google.com/")) null
            else Article(text("title").substringBeforeLast(" - "), link, date)
        }
    }

    /** Από τα αποτελέσματα όλων των αρθρογράφων μιας σελίδας, το πιο πρόσφατο του καθενός. */
    fun pick(query: NewsQuery, results: Map<String, List<Article>>): Map<String, Article> {
        // Ίδιος τίτλος σε πολλούς = κείμενο που απλώς τους αναφέρει ή σελίδα-λίστα.
        val timesSeen = results.values.flatMap { list -> list.map { it.title }.distinct() }.groupingBy { it }.eachCount()
        return results.mapNotNull { (author, articles) ->
            articles.filter { timesSeen[it.title] == 1 && !isListPage(it.title) }
                .filter { !query.midnightOnly || isMidnight(it) }
                .maxByOrNull { it.publishedAt ?: 0 }
                ?.let { author to it }
        }.toMap()
    }

    /** Σελίδες ετικετών («ΙΔΙΩΤΙΚΟ ΧΡΕΟΣ») και ροές, όχι άρθρα. */
    private fun isListPage(title: String) =
        title == title.uppercase() || title == "Τελευταίες ειδήσεις" || title.contains("Feed Page")

    /** Το Liberal δημοσιεύει τις στήλες ακριβώς στις 00:00. */
    private fun isMidnight(article: Article): Boolean {
        val time = java.time.Instant.ofEpochMilli(article.publishedAt ?: return false).atZone(athens).toLocalTime()
        return time.withSecond(0) == LocalTime.MIDNIGHT
    }
}
