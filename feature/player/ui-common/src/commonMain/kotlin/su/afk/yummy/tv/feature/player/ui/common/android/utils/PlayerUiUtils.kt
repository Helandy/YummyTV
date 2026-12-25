package su.afk.yummy.tv.feature.player.ui.common.android.utils

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_count_millions
import su.afk.yummy.tv.feature.player.resources.player_count_thousands

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.formatting.toCompactDecimal

@Composable
fun Int.formatCompactCount(): String = when {
    this >= 1_000_000 -> stringResource(
        Res.string.player_count_millions,
        (this / 1_000_000f).toCompactDecimal(),
    )

    this >= 1_000 -> stringResource(
        Res.string.player_count_thousands,
        (this / 1_000f).toCompactDecimal(),
    )

    else -> toString()
}
