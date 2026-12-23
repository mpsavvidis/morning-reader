package gr.morningreader.ui

import android.annotation.SuppressLint
import android.content.Context
import android.text.TextUtils
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume

data class ReadableArticle(val title: String, val byline: String, val html: String, val length: Int)

/** Τα scripts που τρέχουν μέσα στη σελίδα: απόρριψη cookies και εξαγωγή κειμένου. */
class PageScripts(context: Context) {
    private val assets = context.applicationContext.assets
    private fun asset(name: String) = assets.open(name).bufferedReader().use { it.readText() }

    private val consent = asset("consent.js")
    private val extract =
        "(function(){if(!window.__morningReader){${asset("readability.js")}\n${asset("reader.js")}}" +
            "return window.__morningReader()})()"

    /** Πριν φορτώσει οτιδήποτε και σε όλα τα πλαίσια, γιατί συχνά το παράθυρο cookies είναι iframe. */
    @SuppressLint("RequiresFeature")
    fun install(view: WebView) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(view, consent, setOf("*"))
        }
    }

    /** Για παλιό WebView χωρίς την παραπάνω δυνατότητα. Δεύτερη εκτέλεση δεν κάνει τίποτα. */
    fun rejectCookies(view: WebView) = view.evaluateJavascript(consent, null)

    suspend fun extract(view: WebView): ReadableArticle? = suspendCancellableCoroutine { continuation ->
        view.evaluateJavascript(extract) { json ->
            if (continuation.isActive) continuation.resume(parseArticle(json))
        }
    }
}

fun parseArticle(json: String?): ReadableArticle? {
    if (json == null || !json.startsWith("{")) return null
    val o = JSONObject(json)
    return ReadableArticle(o.getString("title"), o.getString("byline"), o.getString("html"), o.getInt("length"))
}

fun readerPage(article: ReadableArticle): String {
    val byline = if (article.byline.isEmpty()) "" else "<p class=by>${TextUtils.htmlEncode(article.byline)}</p>"
    return """<!DOCTYPE html><html lang="el"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<style>
body{margin:0;padding:20px 20px 56px;background:#FFFAEF;color:#33241A;font:18px/1.65 sans-serif;overflow-wrap:break-word}
h1{font-size:1.45em;line-height:1.3;margin:0 0 .4em}
h2,h3,h4{font-size:1.15em;line-height:1.35;margin:1.5em 0 .4em}
.by{color:#55601F;font-weight:bold;margin:0 0 1.2em}
a{color:#55601F}
blockquote{margin:1em 0;padding-left:14px;border-left:3px solid #7A4A25}
table{display:block;overflow-x:auto;border-collapse:collapse}td,th{border:1px solid #D9C5A0;padding:4px 8px}
</style></head><body><h1>${TextUtils.htmlEncode(article.title)}</h1>$byline${article.html}</body></html>"""
}

/** Προβολή του καθαρού κειμένου: χωρίς JavaScript και χωρίς καμία λήψη από το δίκτυο. */
fun createReaderView(context: Context, onLink: (String) -> Unit) = WebView(context).apply {
    settings.javaScriptEnabled = false
    settings.blockNetworkLoads = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (request.url.scheme in setOf("http", "https")) onLink(request.url.toString())
            return true
        }
    }
}
