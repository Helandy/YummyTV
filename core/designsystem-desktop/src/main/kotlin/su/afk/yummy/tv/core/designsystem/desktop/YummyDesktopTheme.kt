package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import su.afk.yummy.tv.core.designsystem.theme.YummyShapes
import su.afk.yummy.tv.core.designsystem.theme.toColorScheme
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

/**
 * Единая тема YummyTV для Desktop на базе общих палитр и форм из `:core:designsystem-theme`.
 */
@Composable
fun YummyDesktopTheme(
    appTheme: AppTheme = AppTheme.WARM_AMBER,
    backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (backgroundStyle) {
        BackgroundStyle.SYSTEM -> isSystemInDarkTheme()
        BackgroundStyle.LIGHT -> false
        BackgroundStyle.DARK, BackgroundStyle.AMOLED -> true
    }
    val amoled = backgroundStyle == BackgroundStyle.AMOLED
    val colorScheme = appTheme.toColorScheme(darkTheme = darkTheme, amoled = amoled)

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = YummyShapes,
        content = content,
    )
}
