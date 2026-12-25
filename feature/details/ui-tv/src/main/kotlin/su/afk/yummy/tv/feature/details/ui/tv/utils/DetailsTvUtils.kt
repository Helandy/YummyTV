package su.afk.yummy.tv.feature.details.ui.tv.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.formatting.toCompactDecimal
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_count_millions
import su.afk.yummy.tv.feature.details.resources.details_count_thousands
@Composable
internal fun Int.formatCompactCount(): String = when {
    this >= 1_000_000 -> stringResource(
        Res.string.details_count_millions,
        (this / 1_000_000f).toCompactDecimal(),
    )

    this >= 1_000 -> stringResource(
        Res.string.details_count_thousands,
        (this / 1_000f).toCompactDecimal(),
    )

    else -> toString()
}
