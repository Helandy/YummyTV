package su.afk.yummy.tv.core.designsystem.skeleton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberAnimationsEnabled(): Boolean {
    val powerSaveMode by rememberPowerSaveMode()
    return !UIAccessibilityIsReduceMotionEnabled() && !powerSaveMode
}
