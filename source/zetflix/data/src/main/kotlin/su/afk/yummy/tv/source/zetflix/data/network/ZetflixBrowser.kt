package su.afk.yummy.tv.source.zetflix.data.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONTokener
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams
import java.io.ByteArrayInputStream
import javax.inject.Inject

internal class ZetflixBrowser @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val session = Mutex()

    // Забираем адрес из редиректа каталога, не загружая страницу со скриптами и рекламой.
    suspend fun resolveMirror(catalogUrl: String): String? = session.withLock {
        if (catalogUrl != "https://zet-flix.online/serials/") return@withLock null
        withContext(Dispatchers.Main.immediate) {
            val result = CompletableDeferred<String?>()
            val browser = WebView(context)
            try {
                browser.settings.allowContentAccess = false
                browser.settings.allowFileAccess = false
                browser.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        if (request.isForMainFrame) result.complete(mirrorOrigin(request.url))
                        return true
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        result.complete(mirrorOrigin(Uri.parse(url)))
                    }
                }
                browser.loadUrl(catalogUrl, mapOf("Referer" to "https://www.google.com/"))
                withTimeoutOrNull(10_000) { result.await() }
            } finally {
                browser.stopLoading()
                browser.webViewClient = WebViewClient()
                browser.destroy()
            }
        }
    }

    private fun mirrorOrigin(uri: Uri): String? {
        val host = uri.host ?: return null
        if (uri.scheme != "https" || uri.userInfo != null || uri.port !in listOf(-1, 443)) return null
        return "https://$host".takeIf { host.matches(Regex("[a-zA-Z0-9-]+[.]zet-flix[.]online")) }
    }

    // WebView работает только до появления плейлиста. Видео воспроизводит штатный плеер.
    suspend fun load(url: String, movie: Boolean, parse: suspend (String) -> ZetflixStreams?): ZetflixStreams? =
        session.withLock { loadPage(url, movie, parse) }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun loadPage(url: String, movie: Boolean, parse: suspend (String) -> ZetflixStreams?): ZetflixStreams? =
        withContext(Dispatchers.Main.immediate) {
            val result = CompletableDeferred<ZetflixStreams?>()
            val browser = WebView(context)
            try {
                browser.settings.apply {
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    userAgentString = userAgentString.replace(" Mobile", "")
                }
                browser.layout(0, 0, 1280, 720)
                val agent = browser.settings.userAgentString
                browser.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        val uri = request.url
                        val host = uri.host.orEmpty()
                        val cdn = host.endsWith(".sevstar933krop.com")
                        val allowed = host.endsWith(".zet-flix.online") || host.endsWith(".fotpro135alto.com") ||
                            cdn || (host == "cdn.jsdelivr.net" && uri.path.orEmpty().contains("p2p-media-loader"))
                        if (uri.scheme != "https" || !allowed || uri.port !in listOf(-1, 443)) {
                            return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf()))
                        }
                        if (movie && cdn && uri.path?.endsWith("/index.m3u8") == true) {
                            val headers = request.requestHeaders.filterKeys {
                                it.equals("Referer", true) || it.equals("Origin", true)
                            } + ("User-Agent" to agent)
                            result.complete(ZetflixStreams(uri.toString(), headers, linkedMapOf()))
                        }
                        return null
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        if (result.isCompleted || !url.startsWith("https://") || !url.contains("/iplayer/videodb.php")) return
                        view.evaluateJavascript(
                            """document.body && document.body.innerText.trim() === 'video_not_found' ?
                                'missing' : Array.from(document.scripts).find(s=>s.textContent.includes('new Playerjs('))?.textContent""",
                        ) { json ->
                            if (result.isCompleted) return@evaluateJavascript
                            val script = runCatching { JSONTokener(json).nextValue() as? String }.getOrNull()
                            if (script == "missing") result.complete(null)
                            else if (!script.isNullOrBlank()) launch { result.complete(parse(script)) }
                        }
                    }
                }
                // PHPSESSID предыдущей страницы может вернуть ответ о снятом видео при смене тайтла.
                val cleared = CompletableDeferred<Unit>()
                CookieManager.getInstance().setCookie(url, "PHPSESSID=; Max-Age=0; Path=/; Secure") { cleared.complete(Unit) }
                withTimeoutOrNull(1_000) { cleared.await() }
                browser.loadUrl(url)
                withTimeoutOrNull(25_000) { result.await() }
            } finally {
                result.cancel()
                browser.stopLoading()
                browser.webViewClient = WebViewClient()
                browser.destroy()
            }
        }
}
