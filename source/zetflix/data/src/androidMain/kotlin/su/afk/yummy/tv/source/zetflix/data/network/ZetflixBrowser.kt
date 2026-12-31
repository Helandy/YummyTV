package su.afk.yummy.tv.source.zetflix.data.network

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONTokener
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.source.zetflix.data.utils.hasPublicAddress
import su.afk.yummy.tv.source.zetflix.data.utils.mirrorOrigin
import su.afk.yummy.tv.source.zetflix.data.utils.publicHttps
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams
import java.io.ByteArrayInputStream
import java.net.URI

internal class ZetflixBrowser(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) : ZetflixWebBrowser {
    private val session = Mutex()

    // Забираем адрес из редиректа каталога, не загружая страницу со скриптами и рекламой.
    override suspend fun resolveMirror(catalogUrl: String): String? = session.withLock {
        val catalog = publicHttps(catalogUrl) ?: return@withLock null
        if (!withContext(Dispatchers.IO) { catalog.hasPublicAddress() }) return@withLock null
        withContext(Dispatchers.Main.immediate) {
            val result = CompletableDeferred<String?>()
            val browser = WebView(context)
            try {
                browser.settings.allowContentAccess = false
                browser.settings.allowFileAccess = false
                browser.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        if (request.isForMainFrame) result.complete(mirrorOrigin(request.url.toString(), catalog.host))
                        return true
                    }

                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) {
                        result.complete(mirrorOrigin(url, catalog.host))
                    }
                }
                browser.loadUrl(catalogUrl, mapOf("Referer" to "https://www.google.com/"))
                withTimeoutOrNull(10_000) { result.await() }
            } finally {
                browser.stopLoading()
                browser.webViewClient = WebViewClient()
                browser.destroy()
            }
        }.takeIf { address ->
            address != null && withContext(Dispatchers.IO) { publicHttps(address)?.hasPublicAddress() == true }
        }
    }

    // WebView работает только до появления плейлиста. Видео воспроизводит штатный плеер.
    override suspend fun load(
        url: String,
        movie: Boolean,
        parse: suspend (String) -> ZetflixStreams?,
    ): ZetflixStreams? = session.withLock { loadPage(url, movie, parse) }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun loadPage(
        url: String,
        movie: Boolean,
        parse: suspend (String) -> ZetflixStreams?,
    ): ZetflixStreams? = withContext(Dispatchers.Main.immediate) {
        val mirror = publicHttps(url)?.host ?: return@withContext null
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
                @Volatile
                private var playerHost: String? = null

                override fun onPageStarted(
                    view: WebView,
                    address: String,
                    favicon: Bitmap?,
                ) {
                    val page = publicHttps(address)
                    playerHost = page?.host?.takeIf { movie && page.encodedPath.startsWith("/movie/") }
                }

                override fun doUpdateVisitedHistory(
                    view: WebView,
                    address: String,
                    isReload: Boolean,
                ) {
                    val page = publicHttps(address) ?: return
                    if (movie && page.encodedPath.startsWith("/movie/")) playerHost = page.host
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    if (!request.isForMainFrame || playerHost != null) return true
                    val page = publicHttps(request.url.toString()) ?: return true
                    if (movie && page.encodedPath.startsWith("/movie/")) {
                        playerHost = page.host
                        return false
                    }
                    return page.toString() != url
                }

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    fun blocked() = WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf()))
                    val uri = publicHttps(request.url.toString()) ?: return blocked()
                    val path = uri.encodedPath
                    // Перед редиректом зеркало повторяет запрос с другими параметрами.
                    val player = playerHost
                    val embed = player == null && uri.host == mirror && path == "/iplayer/videodb.php"
                    return when {
                        request.isForMainFrame || embed -> {
                            val allowedMainFrame = !request.isForMainFrame ||
                                uri.toString() == url ||
                                (movie && path.startsWith("/movie/"))
                            if (allowedMainFrame && uri.hasPublicAddress()) null else blocked()
                        }

                        player == null ||
                            request.requestHeaders.entries.firstOrNull { it.key.equals("Referer", true) }
                                ?.value?.let(::publicHttps)?.host != player -> blocked()

                        else -> {
                            val script = path.endsWith(".js") &&
                                (
                                    path.startsWith("/content/stream/scripts/") ||
                                        path.substringAfterLast('/').startsWith("p2p-media-loader")
                                    )
                            val isAllowedAsset = script || path.endsWith(".txt")
                            if (!isAllowedAsset && path.endsWith(".m3u8", true) && !result.isCompleted) {
                                val headers = request.requestHeaders.filterKeys {
                                    it.equals("Referer", true) || it.equals("Origin", true)
                                } + (HttpHeaderNames.USER_AGENT to agent)
                                val javaUri = runCatching { URI(uri.toString()) }.getOrNull()
                                if (javaUri != null &&
                                    runCatching { verifyManifest(okHttpClient, javaUri, headers) }.getOrDefault(false)
                                ) {
                                    result.complete(ZetflixStreams(uri.toString(), headers, linkedMapOf()))
                                }
                            }
                            if (isAllowedAsset && uri.hasPublicAddress()) null else blocked()
                        }
                    }
                }

                override fun onPageFinished(
                    view: WebView,
                    address: String,
                ) {
                    if (result.isCompleted || address != url) return
                    view.evaluateJavascript(
                        """document.body && document.body.innerText.trim() === 'video_not_found' ?
                                'missing' : Array.from(document.scripts).find(s=>s.textContent.includes('new Playerjs('))?.textContent""",
                    ) { json ->
                        if (result.isCompleted) return@evaluateJavascript
                        val script = runCatching { JSONTokener(json).nextValue() as? String }.getOrNull()
                        if (script == "missing") {
                            result.complete(null)
                        } else if (!script.isNullOrBlank()) {
                            launch { result.complete(parse(script)) }
                        }
                    }
                }
            }
            // PHPSESSID предыдущей страницы может вернуть ответ о снятом видео при смене тайтла.
            val cleared = CompletableDeferred<Unit>()
            CookieManager.getInstance().setCookie(url, "PHPSESSID=; Max-Age=0; Path=/; Secure") {
                cleared.complete(Unit)
            }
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
