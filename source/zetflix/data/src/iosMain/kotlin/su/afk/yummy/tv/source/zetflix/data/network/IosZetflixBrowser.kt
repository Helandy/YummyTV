@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.source.zetflix.data.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import kotlinx.cinterop.CValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.setValue
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.source.zetflix.data.utils.hasPublicAddress
import su.afk.yummy.tv.source.zetflix.data.utils.isVideoManifest
import su.afk.yummy.tv.source.zetflix.data.utils.mirrorOrigin
import su.afk.yummy.tv.source.zetflix.data.utils.publicHttps
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams

/**
 * iOS-реализация [ZetflixWebBrowser] поверх `WKWebView` с эфемерным `nonPersistentDataStore`
 * (cookies и `PHPSESSID` изолированы для каждого запроса).
 */
internal class IosZetflixBrowser(private val httpClient: HttpClient) : ZetflixWebBrowser {

    private val session = Mutex()

    override suspend fun resolveMirror(catalogUrl: String): String? = session.withLock {
        val catalog = publicHttps(catalogUrl) ?: return@withLock null
        if (!withContext(Dispatchers.IO) { catalog.hasPublicAddress() }) return@withLock null
        val candidate = withContext(Dispatchers.Main) {
            val result = CompletableDeferred<String?>()
            val config = WKWebViewConfiguration().apply {
                websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
            }
            val webView = WKWebView(frame = ZERO_FRAME, configuration = config)
            val delegate = object : NSObject(), WKNavigationDelegateProtocol {
                override fun webView(
                    webView: WKWebView,
                    decidePolicyForNavigationAction: WKNavigationAction,
                    decisionHandler: (WKNavigationActionPolicy) -> Unit,
                ) {
                    val targetUrl = decidePolicyForNavigationAction.request.URL?.absoluteString
                    val isMain = decidePolicyForNavigationAction.targetFrame?.isMainFrame() != false
                    if (isMain && targetUrl != null) {
                        val origin = mirrorOrigin(targetUrl, catalog.host)
                        if (origin != null) {
                            result.complete(origin)
                            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
                            return
                        }
                    }
                    decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
                }

                override fun webView(
                    webView: WKWebView,
                    didFinishNavigation: WKNavigation?,
                ) {
                    val current = webView.URL?.absoluteString
                    if (current != null) {
                        result.complete(mirrorOrigin(current, catalog.host))
                    } else {
                        result.complete(null)
                    }
                }
            }
            webView.navigationDelegate = delegate
            try {
                val nsUrl = NSURL.URLWithString(catalogUrl) ?: return@withContext null
                val request = NSMutableURLRequest.requestWithURL(nsUrl).apply {
                    setValue("https://www.google.com/", forHTTPHeaderField = "Referer")
                }
                webView.loadRequest(request)
                withTimeoutOrNull(MIRROR_TIMEOUT_MS) { result.await() }
            } finally {
                webView.stopLoading()
                webView.navigationDelegate = null
            }
        }
        candidate?.takeIf { address ->
            withContext(Dispatchers.IO) { publicHttps(address)?.hasPublicAddress() == true }
        }
    }

    override suspend fun load(
        url: String,
        movie: Boolean,
        parse: suspend (String) -> ZetflixStreams?,
    ): ZetflixStreams? = session.withLock {
        val mirror = publicHttps(url)?.host ?: return@withLock null
        withContext(Dispatchers.Main) {
            val result = CompletableDeferred<ZetflixStreams?>()
            val ioScope = CoroutineScope(Dispatchers.IO)
            val contentController = WKUserContentController()
            val config = WKWebViewConfiguration().apply {
                websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
                allowsInlineMediaPlayback = true
                userContentController = contentController
            }
            val webView = WKWebView(frame = DESKTOP_FRAME, configuration = config).apply {
                customUserAgent = DESKTOP_USER_AGENT
            }

            var playerHost: String? = null

            val messageHandler = object : NSObject(), WKScriptMessageHandlerProtocol {
                override fun userContentController(
                    userContentController: WKUserContentController,
                    didReceiveScriptMessage: WKScriptMessage,
                ) {
                    if (result.isCompleted) return
                    val raw = didReceiveScriptMessage.body as? String ?: return
                    val uri = publicHttps(raw) ?: return
                    if (!uri.encodedPath.endsWith(".m3u8", ignoreCase = true)) return
                    val currentPlayerHost = playerHost ?: mirror
                    val headers = mapOf(
                        "Referer" to "https://$currentPlayerHost/",
                        "Origin" to "https://$currentPlayerHost",
                        HttpHeaderNames.USER_AGENT to DESKTOP_USER_AGENT,
                    )
                    ioScope.launch {
                        if (!result.isCompleted && verifyManifestIos(httpClient, uri, headers)) {
                            result.complete(ZetflixStreams(uri.toString(), headers, linkedMapOf()))
                        }
                    }
                }
            }
            contentController.addScriptMessageHandler(messageHandler, name = M3U8_HANDLER_NAME)
            contentController.addUserScript(
                WKUserScript(
                    source = M3U8_HOOK_JS,
                    injectionTime = WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart,
                    forMainFrameOnly = false,
                ),
            )

            val delegate = object : NSObject(), WKNavigationDelegateProtocol {
                override fun webView(
                    webView: WKWebView,
                    decidePolicyForNavigationAction: WKNavigationAction,
                    decisionHandler: (WKNavigationActionPolicy) -> Unit,
                ) {
                    val isMain = decidePolicyForNavigationAction.targetFrame?.isMainFrame() != false
                    val address = decidePolicyForNavigationAction.request.URL?.absoluteString
                    val page = address?.let(::publicHttps)
                    if (isMain && page != null) {
                        if (movie && page.encodedPath.startsWith("/movie/")) {
                            playerHost = page.host
                            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
                            return
                        }
                        if (page.toString() == url ||
                            (page.host == mirror && page.encodedPath == "/iplayer/videodb.php")
                        ) {
                            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
                            return
                        }
                        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
                        return
                    }
                    decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
                }

                override fun webView(
                    webView: WKWebView,
                    didFinishNavigation: WKNavigation?,
                ) {
                    if (result.isCompleted) return
                    val currentAddress = webView.URL?.absoluteString ?: return
                    val page = publicHttps(currentAddress)
                    if (movie && page != null && page.encodedPath.startsWith("/movie/")) {
                        playerHost = page.host
                    }
                    if (currentAddress != url) return
                    webView.evaluateJavaScript(EXTRACT_PLAYERJS_JS) { value, _ ->
                        if (result.isCompleted) return@evaluateJavaScript
                        val script = value as? String ?: return@evaluateJavaScript
                        if (script == "missing") {
                            result.complete(null)
                        } else if (script.isNotBlank()) {
                            ioScope.launch {
                                result.complete(parse(script))
                            }
                        }
                    }
                }
            }
            webView.navigationDelegate = delegate
            try {
                val nsUrl = NSURL.URLWithString(url) ?: return@withContext null
                webView.loadRequest(NSMutableURLRequest.requestWithURL(nsUrl))
                withTimeoutOrNull(LOAD_TIMEOUT_MS) { result.await() }
            } finally {
                result.cancel()
                webView.stopLoading()
                webView.navigationDelegate = null
                contentController.removeScriptMessageHandlerForName(M3U8_HANDLER_NAME)
            }
        }
    }

    private suspend fun verifyManifestIos(
        client: HttpClient,
        start: Url,
        headers: Map<String, String>,
    ): Boolean {
        if (!start.hasPublicAddress()) return false
        return runCatching {
            val response = client.get(start.toString()) {
                expectSuccess = false
                timeout {
                    connectTimeoutMillis = 4_000
                    requestTimeoutMillis = 6_000
                }
                headers.forEach { (k, v) -> header(k, v) }
            }
            if (response.status.value !in 200..299) return false
            isVideoManifest(response.bodyAsText().take(65_536))
        }.getOrDefault(false)
    }

    private companion object {
        const val MIRROR_TIMEOUT_MS = 10_000L
        const val LOAD_TIMEOUT_MS = 25_000L
        const val M3U8_HANDLER_NAME = "zetflixM3u8"
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Safari/605.1.15"
        val ZERO_FRAME: CValue<CGRect> = CGRectMake(0.0, 0.0, 0.0, 0.0)
        val DESKTOP_FRAME: CValue<CGRect> = CGRectMake(0.0, 0.0, 1280.0, 720.0)

        const val EXTRACT_PLAYERJS_JS = """
            (function() {
                if (document.body && document.body.innerText.trim() === 'video_not_found') return 'missing';
                var s = Array.from(document.scripts).find(function(x) { return x.textContent && x.textContent.indexOf('new Playerjs(') !== -1; });
                return s ? s.textContent : '';
            })();
        """

        const val M3U8_HOOK_JS = """
            (function() {
                function notify(u) {
                    try {
                        if (typeof u === 'string' && u.toLowerCase().indexOf('.m3u8') !== -1) {
                            window.webkit.messageHandlers.zetflixM3u8.postMessage(u);
                        }
                    } catch (e) {}
                }
                var origOpen = XMLHttpRequest.prototype.open;
                XMLHttpRequest.prototype.open = function(method, url) {
                    notify(url);
                    return origOpen.apply(this, arguments);
                };
                if (window.fetch) {
                    var origFetch = window.fetch;
                    window.fetch = function(input) {
                        notify(typeof input === 'string' ? input : (input && input.url));
                        return origFetch.apply(this, arguments);
                    };
                }
            })();
        """
    }
}
