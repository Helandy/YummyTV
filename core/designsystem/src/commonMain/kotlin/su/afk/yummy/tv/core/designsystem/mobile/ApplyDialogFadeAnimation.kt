package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties

@Composable
internal expect fun ApplyDialogFadeAnimation()

/** [DialogProperties] для диалогов с полями ввода, которым нужен `imePadding()`. */
expect fun imeDialogProperties(): DialogProperties
