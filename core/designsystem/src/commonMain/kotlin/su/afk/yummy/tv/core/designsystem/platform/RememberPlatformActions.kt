package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberPlatformOpenUrl(): (String) -> Unit

@Composable
expect fun rememberPlatformShareText(): (text: String, title: String?) -> Unit

@Composable
expect fun rememberPlatformShowToast(): (String) -> Unit

@Composable
expect fun rememberPlatformCopyToClipboard(): (text: String, label: String?) -> Unit
