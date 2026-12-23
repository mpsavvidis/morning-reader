package gr.morningreader

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.time.Duration

/** Ανοίγει την πραγματική εφαρμογή· η λίστα πρέπει να φαίνεται ακόμη και χωρίς δίκτυο. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class HomeScreenTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    /** Για έλεγχο με το μάτι και πραγματικό δίκτυο: SCREENSHOT_DIR=... ./gradlew testDebugUnitTest */
    private val screenshots: String? = System.getenv("SCREENSHOT_DIR")

    private fun save(view: View, name: String) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(screenshots!!, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun showsBundledListAndSettings() {
        rule.waitUntil(20_000) { rule.onAllNodesWithText("Μανόλης Καψής").fetchSemanticsNodes().isNotEmpty() }
        if (screenshots != null) {
            // Το κουμπί ενεργοποιείται ξανά όταν τελειώσει η ανανέωση.
            rule.waitUntil(60_000) {
                runCatching { rule.onNodeWithContentDescription("Ανανέωση").assertIsEnabled() }.isSuccess
            }
            save(rule.activity.window.decorView, "home.png")
            val icon = rule.activity.getDrawable(R.mipmap.ic_launcher)!!
            val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, 432, 432)
            icon.draw(Canvas(bitmap))
            File(screenshots, "icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            for ((author, file) in listOf("Ζαχαρίας Ζούπης" to "liberal.png", "Ξένια Κουναλάκη" to "kathimerini.png")) {
                rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(author))
                rule.waitForIdle()
                save(rule.activity.window.decorView, file)
            }
        }
        // Πεδίο κειμένου μέσα σε διάλογο δεν γίνεται ποτέ «idle» στο Robolectric, άρα χειροκίνητο ρολόι.
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Ρυθμίσεις").performClick()
        repeat(5) {
            rule.mainClock.advanceTimeBy(200)
            rule.runOnUiThread { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)) }
        }
        assertTrue(ShadowDialog.getLatestDialog().isShowing)
        if (screenshots != null) save(ShadowDialog.getLatestDialog().window!!.decorView, "settings.png")
    }
}
