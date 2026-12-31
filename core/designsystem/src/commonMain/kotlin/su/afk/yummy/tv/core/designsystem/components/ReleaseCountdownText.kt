package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import su.afk.yummy.tv.core.common.episode.EpisodeReleaseCountdown
import su.afk.yummy.tv.core.common.episode.releaseCountdown
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.core_release_in_days
import su.afk.yummy.tv.core.designsystem.ui.resources.core_release_in_hours
import su.afk.yummy.tv.core.designsystem.ui.resources.core_release_in_minutes

/** «До выхода серии 2 дня»; `null`, если даты нет или серия уже вышла. */
@Composable
fun releaseCountdownText(
    nextEpisodeAtSeconds: Long?,
    nowEpochSeconds: Long,
): String? {
    val countdown = releaseCountdown(nextEpisodeAtSeconds, nowEpochSeconds) ?: return null
    val resource = when (countdown.unit) {
        EpisodeReleaseCountdown.TimeUnit.DAYS -> Res.plurals.core_release_in_days
        EpisodeReleaseCountdown.TimeUnit.HOURS -> Res.plurals.core_release_in_hours
        EpisodeReleaseCountdown.TimeUnit.MINUTES -> Res.plurals.core_release_in_minutes
    }
    return pluralStringResource(resource, countdown.value, countdown.value)
}

/**
 * «пт, 25 окт., 18:30» — когда выйдет серия, в локали и 12/24-часовом формате устройства;
 * `null`, если даты нет или серия уже вышла.
 */
@Composable
expect fun releaseDateText(
    nextEpisodeAtSeconds: Long?,
    nowEpochSeconds: Long,
): String?
