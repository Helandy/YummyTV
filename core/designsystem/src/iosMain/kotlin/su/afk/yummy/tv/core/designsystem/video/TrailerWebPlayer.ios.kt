package su.afk.yummy.tv.core.designsystem.video

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.UIKit.UIColor
import platform.WebKit.WKAudiovisualMediaTypeNone
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
actual class TrailerWebPlayerController actual constructor() {
    internal var webView: WKWebView? = null

    actual fun togglePlayback() {
        val js = """
            (function() {
                var v = document.querySelector('video');
                if (v) { if (v.paused) v.play(); else v.pause(); }
            })();
        """.trimIndent()
        webView?.evaluateJavaScript(js, completionHandler = null)
    }

    actual fun seekBy(seconds: Int) {
        val js = """
            (function() {
                var v = document.querySelector('video');
                if (v && !isNaN(v.currentTime)) {
                    v.currentTime = Math.max(0, v.currentTime + ($seconds));
                }
            })();
        """.trimIndent()
        webView?.evaluateJavaScript(js, completionHandler = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun TrailerWebPlayer(
    videoId: String?,
    embedUrl: String,
    controller: TrailerWebPlayerController,
    onError: () -> Unit,
    modifier: Modifier,
) {
    val targetUrl = videoId?.takeIf { it.isNotBlank() }?.let { id ->
        "https://www.youtube.com/embed/$id?playsinline=1&autoplay=1&rel=0"
    } ?: embedUrl

    DisposableEffect(controller) {
        onDispose {
            controller.webView?.stopLoading()
            controller.webView = null
        }
    }

    UIKitView(
        modifier = modifier.background(Color.Black),
        factory = {
            val config = WKWebViewConfiguration().apply {
                allowsInlineMediaPlayback = true
                mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeNone
            }
            val delegate = TrailerNavigationDelegate(onError = onError)
            WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                opaque = false
                backgroundColor = UIColor.blackColor
                scrollView.scrollEnabled = false
                navigationDelegate = delegate
                controller.webView = this
                NSURL.URLWithString(targetUrl)?.let { nsUrl ->
                    loadRequest(NSURLRequest.requestWithURL(nsUrl))
                } ?: onError()
            }
        },
        update = { view ->
            controller.webView = view
        },
    )
}

private class TrailerNavigationDelegate(private val onError: () -> Unit) :
    NSObject(),
    WKNavigationDelegateProtocol {
    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onError()
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onError()
    }
}
