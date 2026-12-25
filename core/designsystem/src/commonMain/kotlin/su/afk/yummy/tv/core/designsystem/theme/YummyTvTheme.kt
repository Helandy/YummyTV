package su.afk.yummy.tv.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

expect val isDynamicColorSupported: Boolean

@Composable
expect fun AppTheme.previewColor(): Color

@Composable
expect fun YummyTvTheme(
    appTheme: AppTheme = AppTheme.WARM_AMBER,
    backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
    isTelevision: Boolean? = null,
    content: @Composable () -> Unit,
)
