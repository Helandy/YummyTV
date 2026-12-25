package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import su.afk.yummy.tv.core.designsystem.seasonal.PumpkinLoader
import su.afk.yummy.tv.core.designsystem.seasonal.rememberSeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun YummyLoadingIndicator(
    modifier: Modifier,
    color: Color,
    strokeWidth: Dp,
) {
    if (strokeWidth == Dp.Unspecified && rememberSeasonalTheme() == SeasonalTheme.HALLOWEEN) {
        PumpkinLoader(modifier)
    } else if (strokeWidth == Dp.Unspecified) {
        CircularWavyProgressIndicator(
            modifier = modifier,
            color = color.takeOrElse { WavyProgressIndicatorDefaults.indicatorColor },
        )
    } else {
        CircularProgressIndicator(
            modifier = modifier,
            color = color.takeOrElse { ProgressIndicatorDefaults.circularColor },
            strokeWidth = strokeWidth,
        )
    }
}

private inline fun Color.takeOrElse(block: () -> Color): Color = if (this != Color.Unspecified) this else block()
