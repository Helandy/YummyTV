package su.afk.yummy.tv.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

actual val isDynamicColorSupported: Boolean = false

@Composable
actual fun AppTheme.previewColor(): Color {
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return accentColor(darkSurface)
}

@Composable
actual fun YummyTvTheme(
    appTheme: AppTheme,
    backgroundStyle: BackgroundStyle,
    isTelevision: Boolean?,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (backgroundStyle) {
        BackgroundStyle.SYSTEM -> isSystemInDarkTheme()
        BackgroundStyle.LIGHT -> false
        BackgroundStyle.DARK, BackgroundStyle.AMOLED -> true
    }
    val amoled = backgroundStyle == BackgroundStyle.AMOLED
    MaterialTheme(
        colorScheme = appTheme.toColorScheme(darkTheme = darkTheme, amoled = amoled),
        content = content,
    )
}
