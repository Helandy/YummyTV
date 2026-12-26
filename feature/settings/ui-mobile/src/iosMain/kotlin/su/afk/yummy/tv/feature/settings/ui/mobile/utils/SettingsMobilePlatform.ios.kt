package su.afk.yummy.tv.feature.settings.ui.mobile.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.koin.core.qualifier.named
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import su.afk.yummy.tv.core.di.LocalAppKoin

@Composable
internal actual fun rememberPlatformRestartApplication(): () -> Boolean = { false }

@Composable
internal actual fun rememberPlatformColdRestartApplication(): () -> Boolean = { false }

@Composable
internal actual fun rememberPlatformShareLogs(onFallbackSave: () -> Unit): (uri: String) -> Unit =
    remember(onFallbackSave) {
        { path ->
            val trimmed = path.trim()
            if (trimmed.isEmpty()) {
                onFallbackSave()
            } else {
                val fileUrl = if (trimmed.startsWith("file://")) {
                    NSURL.URLWithString(trimmed)
                } else {
                    NSURL.fileURLWithPath(trimmed)
                }
                val presenter = findTopViewController()
                if (fileUrl == null || presenter == null) {
                    onFallbackSave()
                } else {
                    val controller = UIActivityViewController(
                        activityItems = listOf(fileUrl),
                        applicationActivities = null,
                    )
                    presenter.presentViewController(controller, animated = true, completion = null)
                }
            }
        }
    }

@Composable
internal actual fun rememberIsDebugBuild(): Boolean {
    val koin = LocalAppKoin.current
    return remember(koin) {
        koin?.getOrNull<Boolean>(named("isDebugBuild")) ?: false
    }
}

private fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val window = scenes.asSequence()
        .mapNotNull { it as? UIWindowScene }
        .flatMap { it.windows.asSequence() }
        .mapNotNull { it as? UIWindow }
        .firstOrNull { it.isKeyWindow() }
        ?: UIApplication.sharedApplication.keyWindow
    var top = window?.rootViewController ?: return null
    while (top.presentedViewController != null) {
        top = top.presentedViewController!!
    }
    return top
}
