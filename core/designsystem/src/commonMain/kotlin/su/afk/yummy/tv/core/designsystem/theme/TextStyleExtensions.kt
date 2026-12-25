package su.afk.yummy.tv.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

private const val TABULAR_NUMERALS = "tnum"

fun TextStyle.tabularNumerals(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMERALS)

fun TextStyle.overline(): TextStyle = copy(letterSpacing = 0.8.sp)
