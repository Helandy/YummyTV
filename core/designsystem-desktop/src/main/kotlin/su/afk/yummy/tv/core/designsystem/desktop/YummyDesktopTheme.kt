package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import su.afk.yummy.tv.core.designsystem.theme.YummyShapes
import su.afk.yummy.tv.core.designsystem.theme.toColorScheme
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

private const val TABULAR_NUMERALS = "tnum"

@Composable
private fun rememberYummyDesktopTypography(): Typography {
    val fontFamily = FontFamily(
        Font(Res.font.onest_regular, FontWeight.Normal),
        Font(Res.font.onest_medium, FontWeight.Medium),
        Font(Res.font.onest_semibold, FontWeight.SemiBold),
        Font(Res.font.onest_semibold, FontWeight.Bold),
    )

    fun style(
        size: Int,
        lineHeight: Int,
        weight: FontWeight = FontWeight.Normal,
        tabular: Boolean = false,
    ) = TextStyle(
        fontFamily = fontFamily,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontFeatureSettings = if (tabular) TABULAR_NUMERALS else null,
    )

    return Typography(
        displayLarge = style(52, 60, FontWeight.SemiBold),
        displayMedium = style(42, 50, FontWeight.SemiBold),
        displaySmall = style(34, 42, FontWeight.SemiBold),
        headlineLarge = style(30, 38, FontWeight.SemiBold),
        headlineMedium = style(26, 34, FontWeight.SemiBold),
        headlineSmall = style(22, 30, FontWeight.SemiBold),
        titleLarge = style(20, 28, FontWeight.SemiBold),
        titleMedium = style(16, 24, FontWeight.SemiBold),
        titleSmall = style(14, 20, FontWeight.SemiBold),
        bodyLarge = style(16, 24),
        bodyMedium = style(14, 20),
        bodySmall = style(12, 18),
        labelLarge = style(14, 20, FontWeight.SemiBold),
        labelMedium = style(12, 16, FontWeight.SemiBold, tabular = true),
        labelSmall = style(11, 16, FontWeight.Medium, tabular = true),
    )
}

/**
 * Единая тема YummyTV для Desktop на базе общих палитр, форм и шрифта Onest.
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
    val typography = rememberYummyDesktopTypography()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = YummyShapes,
        content = content,
    )
}
