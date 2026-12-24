package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

@Composable
actual fun YummyLoadingIndicator(
    modifier: Modifier,
    color: Color,
    strokeWidth: Dp,
) {
    val resolvedColor = if (color != Color.Unspecified) color else ProgressIndicatorDefaults.circularColor
    if (strokeWidth == Dp.Unspecified) {
        CircularProgressIndicator(modifier = modifier, color = resolvedColor)
    } else {
        CircularProgressIndicator(modifier = modifier, color = resolvedColor, strokeWidth = strokeWidth)
    }
}
