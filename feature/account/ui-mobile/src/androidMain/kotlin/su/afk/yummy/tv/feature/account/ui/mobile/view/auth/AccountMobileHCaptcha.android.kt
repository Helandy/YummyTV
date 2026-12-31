package su.afk.yummy.tv.feature.account.ui.mobile.view.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal actual fun AccountMobileHCaptcha(
    siteKey: String,
    onSolved: (String) -> Unit,
    onExpired: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier,
) {
    val currentOnSolved by rememberUpdatedState(onSolved)
    val currentOnExpired by rememberUpdatedState(onExpired)
    val currentOnFailed by rememberUpdatedState(onFailed)

    val html = remember(siteKey) { mobileCaptchaHtml(siteKey) }
    var loading by remember(siteKey) { mutableStateOf(true) }
    Box(
        modifier = modifier.defaultMinSize(minHeight = 450.dp),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    webViewClient = object : WebViewClient() {
                        // Мост YummyCaptcha доступен любому загруженному фрейму: уход главной
                        // страницы на сторонний хост запрещаем, пускаем только капчу и сайт.
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val target = request ?: return false
                            return target.isForMainFrame && !target.url.host.isTrustedCaptchaHost()
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?,
                        ) {
                            loading = true
                        }

                        override fun onPageFinished(
                            view: WebView?,
                            url: String?,
                        ) {
                            loading = false
                        }
                    }
                    webChromeClient = WebChromeClient()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    addJavascriptInterface(
                        MobileCaptchaBridge(
                            onSolvedState = { currentOnSolved },
                            onExpiredState = { currentOnExpired },
                            onFailedState = { currentOnFailed },
                        ),
                        "YummyCaptcha",
                    )
                    loadDataWithBaseURL("https://yummyani.me/", html, "text/html", "utf-8", null)
                }
            },
            onRelease = { webView ->
                webView.removeJavascriptInterface("YummyCaptcha")
                webView.stopLoading()
                webView.destroy()
            },
        )
        if (loading) YummyLoadingIndicator()
    }
}

private class MobileCaptchaBridge(
    private val onSolvedState: () -> (String) -> Unit,
    private val onExpiredState: () -> () -> Unit,
    private val onFailedState: () -> () -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onSolved(token: String) {
        handler.post { onSolvedState()(token) }
    }

    @JavascriptInterface
    fun onExpired() {
        handler.post { onExpiredState()() }
    }

    @JavascriptInterface
    fun onError() {
        handler.post { onFailedState()() }
    }
}

private fun mobileCaptchaHtml(siteKey: String) = """
    <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1.0">
    <style>html,body{margin:0;background:transparent}body{display:flex;justify-content:center}</style>
    <script>
      function solved(token){window.YummyCaptcha.onSolved(token||"")}
      function expired(){window.YummyCaptcha.onExpired()}
      function failed(){window.YummyCaptcha.onError()}
    </script><script src="https://js.hcaptcha.com/1/api.js" async defer></script></head>
    <!-- data-theme фиксирован тёмным: приложение не имеет светлой темы (см. YummyTvTheme). -->
    <body><div class="h-captcha" data-sitekey="$siteKey" data-theme="dark"
    data-callback="solved" data-expired-callback="expired" data-error-callback="failed"></div></body></html>
""".trimIndent()

private val TrustedCaptchaHosts = listOf("hcaptcha.com", "yummyani.me")

private fun String?.isTrustedCaptchaHost(): Boolean {
    val host = this?.lowercase() ?: return false
    return TrustedCaptchaHosts.any { host == it || host.endsWith(".$it") }
}
