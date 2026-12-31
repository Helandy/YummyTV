package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties

@Composable
internal actual fun ApplyDialogFadeAnimation() = Unit

actual fun imeDialogProperties(): DialogProperties = DialogProperties()

actual fun fullscreenDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = false,
    usePlatformInsets = false,
    useSoftwareKeyboardInset = false,
    scrimColor = Color.Transparent,
)

@Composable
actual fun ConfigureFullscreenDarkDialogWindow() = Unit
