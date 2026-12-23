package gr.morningreader

import gr.morningreader.ui.parseArticle
import gr.morningreader.ui.readerPage
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingModeTest {
    @Test fun buildsPage() {
        assertNull(parseArticle("null"))
        assertNull(parseArticle(null))
        val article = parseArticle("""{"title":"Α < Β","byline":"","html":"<P>Κείμενο<\/P>","length":7}""")!!
        val page = readerPage(article)
        assertTrue(page.contains("<h1>Α &lt; Β</h1><P>Κείμενο</P>"))
        System.getenv("SCREENSHOT_DIR")?.let { java.io.File(it, "reader-page.html").writeText(page) }
    }
}
