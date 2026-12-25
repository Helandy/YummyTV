package su.afk.yummy.tv.feature.settings.ui.mobile.utils

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberPlatformRestartApplication(): () -> Boolean = { false }

@Composable
internal actual fun rememberPlatformColdRestartApplication(): () -> Boolean = { false }

@Composable
internal actual fun rememberPlatformShareLogs(onFallbackSave: () -> Unit): (uri: String) -> Unit = {
    onFallbackSave()
}

@Composable
internal actual fun rememberIsDebugBuild(): Boolean = false
