package su.afk.yummy.tv.feature.details.episodes.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeRange
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episodes_range_label
/**
 * Ширина диапазона в номерах серий (`1–50`, `51–100`, …) и порог числа серий, выше которого
 * показывается полоса быстрого перехода.
 */
@Composable
fun EpisodeRange.chipLabel(): String =
    if (firstEpisode == lastEpisode) {
        firstEpisode
    } else {
        stringResource(Res.string.details_episodes_range_label, firstEpisode, lastEpisode)
    }
