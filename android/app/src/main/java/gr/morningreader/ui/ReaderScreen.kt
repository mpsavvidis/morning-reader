package gr.morningreader.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

/** Ο σύνδεσμος του Google News ανακατευθύνει ξανά μπροστά, άρα το «πίσω» εκεί θα εγκλώβιζε τον χρήστη. */
private fun cameFromGoogleNews(view: WebView): Boolean {
    val history = view.copyBackForwardList()
    val previous = history.getItemAtIndex(history.currentIndex - 1) ?: return false
    return Uri.parse(previous.url).host == "news.google.com"
}

/**
 * Φορτώνει την κανονική σελίδα και, αν είναι άρθρο, δείχνει από πάνω μόνο το κείμενό της. Η σύνδεση στην Καθημερινή γίνεται στη
 * δική της φόρμα· η εφαρμογή δεν βλέπει κωδικό, μόνο κρατά τα cookies στη συσκευή.
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(startUrl: String, startsWithArticle: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf<String?>(null) }
    var currentUrl by remember { mutableStateOf(startUrl) }

    val scripts = remember { PageScripts(context) }
    var readingMode by rememberSaveable { mutableStateOf(true) }
    var article by remember { mutableStateOf<ReadableArticle?>(null) }
    var page by remember { mutableIntStateOf(0) }
    var preparing by remember { mutableStateOf(startsWithArticle) }

    // Μέχρι να βγει το κείμενο, κρύβει τη μισοφορτωμένη σελίδα. Όχι για πάντα: μπορεί να
    // χρειάζεται ο χρήστης (έλεγχος Cloudflare, σύνδεση).
    LaunchedEffect(Unit) {
        delay(7_000)
        preparing = false
    }
    // Ξαναδιαβάζει για λίγο, γιατί το κείμενο συνδρομητών μπορεί να έρθει μετά την υπόλοιπη σελίδα.
    LaunchedEffect(page) {
        if (page == 0) return@LaunchedEffect
        repeat(16) {
            val found = webView?.let { scripts.extract(it) }
            if (found != null && found.length > (article?.length ?: 0) + 100) {
                article = found
                preparing = false
            }
            delay(500)
        }
    }
    // Χωρίς εικόνες όσο διαβάζουμε κείμενο: πιο γρήγορα και λιγότερα δεδομένα.
    val hideImages = readingMode && (article != null || preparing)
    LaunchedEffect(hideImages, webView) { webView?.settings?.blockNetworkImage = hideImages }

    BackHandler {
        val view = webView
        if (view != null && view.canGoBack() && !cameFromGoogleNews(view)) view.goBack() else onClose()
    }

    Scaffold(
        containerColor = Autumn.frame,
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = {
            TopAppBar(
                colors = autumnTopBarColors(),
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Πίσω στη λίστα") } },
                title = {
                    Text(
                        Uri.parse(currentUrl).host.orEmpty().removePrefix("www."),
                        style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (article != null) IconButton(onClick = { readingMode = !readingMode }) {
                        if (readingMode) Icon(Icons.Default.Language, "Κανονική σελίδα")
                        else Icon(Icons.AutoMirrored.Filled.Article, "Λειτουργία ανάγνωσης")
                    }
                    IconButton(onClick = { webView?.reload() }) { Icon(Icons.Default.Refresh, "Επαναφόρτωση") }
                    IconButton(onClick = { share(context, article?.title ?: title, currentUrl) }) { Icon(Icons.Default.Share, "Κοινοποίηση") }
                    IconButton(onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                        } catch (_: ActivityNotFoundException) { }
                    }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, "Άνοιγμα στον browser") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).imePadding().fillMaxSize()) {
            if (progress < 100) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            // Οι σελίδες σύνδεσης συνδρομητών συχνά φορτώνουν από άλλο domain.
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                // http(s) μένει εδώ· intent://, market:// κ.λπ. αγνοούνται.
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                                    request.url.scheme !in setOf("http", "https")

                                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                    currentUrl = url
                                    title = null
                                    article = null
                                }

                                override fun onPageCommitVisible(view: WebView, url: String) {
                                    scripts.rejectCookies(view)
                                    page++
                                }

                                override fun onPageFinished(view: WebView, url: String) {
                                    currentUrl = url
                                    title = view.title
                                    page++
                                    CookieManager.getInstance().flush()
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                            }
                            scripts.install(this)
                            loadUrl(startUrl)
                            webView = this
                        }
                    },
                    onRelease = { webView = null; it.destroy() },
                )
                val text = article
                if (readingMode && text != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx -> createReaderView(ctx, onLink = { webView?.loadUrl(it) }) },
                        update = { view ->
                            if (view.tag != text) {
                                view.tag = text
                                view.loadDataWithBaseURL(null, readerPage(text), "text/html", "utf-8", null)
                            }
                        },
                        onRelease = { it.destroy() },
                    )
                } else if (readingMode && preparing) {
                    Box(Modifier.fillMaxSize().background(Autumn.card), Alignment.Center) { Text("Ετοιμάζω το κείμενο…") }
                }
            }
        }
    }
}
