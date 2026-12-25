package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import su.afk.yummy.tv.core.platformactions.AndroidPlatformActions

@Composable
actual fun rememberPlatformOpenUrl(): (String) -> Unit {
    val context = LocalContext.current.applicationContext
    val actions = remember(context) { AndroidPlatformActions(context) }
    return remember(actions) { { url -> actions.openUrl(url) } }
}

@Composable
actual fun rememberPlatformShareText(): (text: String, title: String?) -> Unit {
    val context = LocalContext.current.applicationContext
    val actions = remember(context) { AndroidPlatformActions(context) }
    return remember(actions) { { text, title -> actions.shareText(text, title) } }
}

@Composable
actual fun rememberPlatformShowToast(): (String) -> Unit {
    val context = LocalContext.current.applicationContext
    val actions = remember(context) { AndroidPlatformActions(context) }
    return remember(actions) { { message -> actions.showToast(message) } }
}

@Composable
actual fun rememberPlatformCopyToClipboard(): (text: String, label: String?) -> Unit {
    val context = LocalContext.current.applicationContext
    val actions = remember(context) { AndroidPlatformActions(context) }
    return remember(actions) { { text, label -> actions.copyToClipboard(text, label) } }
}
