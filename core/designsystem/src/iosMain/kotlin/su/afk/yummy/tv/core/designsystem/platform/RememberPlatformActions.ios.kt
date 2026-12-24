package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import su.afk.yummy.tv.core.platformactions.IosPlatformActions

@Composable
actual fun rememberPlatformOpenUrl(): (String) -> Unit {
    val actions = remember { IosPlatformActions() }
    return remember(actions) { { url -> actions.openUrl(url) } }
}

@Composable
actual fun rememberPlatformShareText(): (text: String, title: String?) -> Unit {
    val actions = remember { IosPlatformActions() }
    return remember(actions) { { text, title -> actions.shareText(text, title) } }
}
