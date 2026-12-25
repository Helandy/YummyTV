package su.afk.yummy.tv.feature.library.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

@Composable
actual fun KeepTransferScreenOnEffect(keepScreenOn: Boolean) {
    if (!keepScreenOn) return
    DisposableEffect(Unit) {
        val app = UIApplication.sharedApplication
        val previous = app.idleTimerDisabled
        app.idleTimerDisabled = true
        onDispose { app.idleTimerDisabled = previous }
    }
}
