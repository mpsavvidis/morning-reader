package gr.morningreader

import gr.morningreader.data.GoogleNews
import gr.morningreader.data.NewsQuery
import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleNewsTest {
    private fun item(title: String, date: String) =
        "<item><title>$title - Liberal.gr</title><link>https://news.google.com/rss/articles/x</link><pubDate>$date GMT</pubDate></item>"
    private fun parse(vararg items: String) = GoogleNews.parse("<rss><channel>${items.joinToString("")}</channel></rss>")

    @Test fun picksLatestOwnColumn() {
        val a = parse(
            item("Είδηση - με παύλα", "Wed, 23 Dec 2026 07:32:00"), // όχι μεσάνυχτα
            item("ΙΔΙΩΤΙΚΟ ΧΡΕΟΣ", "Tue, 22 Dec 2026 22:00:00"),
            item("Κοινό", "Tue, 22 Dec 2026 22:00:00"),
            item("Παλιό", "Sun, 20 Dec 2026 22:00:00"),
            item("Στήλη", "Mon, 21 Dec 2026 22:00:00"),
        )
        val b = parse(item("Κοινό", "Tue, 22 Dec 2026 22:00:00"))
        val results = mapOf("Α" to a, "Β" to b)
        assertEquals(mapOf("Α" to "Στήλη"), GoogleNews.pick(NewsQuery("liberal.gr", true), results).mapValues { it.value.title })
        assertEquals("Είδηση - με παύλα", GoogleNews.pick(NewsQuery("liberal.gr", false), results)["Α"]?.title)
    }
}
