package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import su.afk.yummy.tv.core.designsystem.R

@Composable
internal actual fun ApplyDialogFadeAnimation() {
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { dialogWindow?.setWindowAnimations(R.style.YummyDialogFadeAnimation) }
}

actual fun imeDialogProperties(): DialogProperties = DialogProperties(decorFitsSystemWindows = false)
