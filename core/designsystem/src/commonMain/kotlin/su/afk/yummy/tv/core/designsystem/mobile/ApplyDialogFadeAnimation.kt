package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties

@Composable
internal expect fun ApplyDialogFadeAnimation()

/** [DialogProperties] для диалогов с полями ввода, которым нужен `imePadding()`. */
expect fun imeDialogProperties(): DialogProperties

/** [DialogProperties] для полноэкранных диалогов (edge-to-edge без системного scrim и лимита ширины). */
expect fun fullscreenDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
): DialogProperties

/** Настраивает окно полноэкранного тёмного диалога (убирает dim и делает иконки системных баров светлыми). */
@Composable
expect fun ConfigureFullscreenDarkDialogWindow()
