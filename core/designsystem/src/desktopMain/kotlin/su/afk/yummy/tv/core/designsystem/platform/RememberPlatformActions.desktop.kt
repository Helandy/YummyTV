package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable

@Composable
actual fun rememberPlatformOpenUrl(): (String) -> Unit = {}

@Composable
actual fun rememberPlatformShareText(): (text: String, title: String?) -> Unit = { _, _ -> }

@Composable
actual fun rememberPlatformShowToast(): (String) -> Unit = {}

@Composable
actual fun rememberPlatformCopyToClipboard(): (text: String, label: String?) -> Unit = { _, _ -> }
