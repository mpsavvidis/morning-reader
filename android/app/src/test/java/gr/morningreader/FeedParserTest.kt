package gr.morningreader

import gr.morningreader.data.FeedParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FeedParserTest {
    private fun feed(article: String) = """{"generatedAt":"2026-12-23T05:40:00+02:00","sources":[
        {"id":"s","name":"S","home":"https://s.gr/","authors":[{"name":"Α","article":$article}]}]}"""

    @Test fun readsArticle() {
        val row = FeedParser.parse(feed("""{"title":"Τ","url":"https://s.gr/1","publishedAt":"2026-12-23T00:00:00+02:00"}""")).sources.single().authors.single().article
        assertEquals("Τ", row?.title)
        assertEquals(1797976800000L, row?.publishedAt)
    }

    @Test fun missingArticleAndDate() {
        assertNull(FeedParser.parse(feed("null")).sources.single().authors.single().article)
        val row = FeedParser.parse(feed("""{"title":"Τ","url":"https://s.gr/1","publishedAt":null}""")).sources.single().authors.single().article
        assertEquals("Τ", row?.title)
        assertNull(row?.publishedAt)
    }

    @Test fun rejectsNonHttpsAndEmpty() {
        assertNull(FeedParser.parse(feed("""{"title":"Τ","url":"javascript:alert(1)"}""")).sources.single().authors.single().article)
        assertThrows(IllegalArgumentException::class.java) {
            FeedParser.parse("""{"generatedAt":"2026-12-23T05:40:00+02:00","sources":[]}""")
        }
    }
}
