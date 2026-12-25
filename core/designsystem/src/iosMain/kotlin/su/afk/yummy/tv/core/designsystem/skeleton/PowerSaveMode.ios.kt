package su.afk.yummy.tv.core.designsystem.skeleton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import platform.Foundation.NSProcessInfo
import platform.Foundation.isLowPowerModeEnabled

@Composable
actual fun rememberPowerSaveMode(): State<Boolean> =
    remember { mutableStateOf(NSProcessInfo.processInfo.isLowPowerModeEnabled()) }
