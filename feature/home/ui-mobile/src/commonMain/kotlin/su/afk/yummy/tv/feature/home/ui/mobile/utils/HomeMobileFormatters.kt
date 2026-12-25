package su.afk.yummy.tv.feature.home.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.formatting.formatAirDate
import su.afk.yummy.tv.core.utils.formatting.millisToClockTime
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_episode
import su.afk.yummy.tv.feature.home.resources.home_episode_number
import su.afk.yummy.tv.feature.home.resources.home_new_episode_badge
import su.afk.yummy.tv.feature.home.resources.home_new_episode_badge_watched
internal fun HomeFeedSectionType.showMobileCardMetadata(): Boolean = when (this) {
    HomeFeedSectionType.MY_NEW_EPISODES,
    HomeFeedSectionType.NEW_RELEASES,
    HomeFeedSectionType.NEW_TITLES,
    HomeFeedSectionType.RECOMMENDATIONS,
    HomeFeedSectionType.ANNOUNCEMENTS,
    HomeFeedSectionType.COLLECTIONS -> false
}

@Composable
internal fun HomeContinueWatchingItem.episodeSubtitle(): String =
    if (episode.isBlank()) {
        stringResource(Res.string.home_episode)
    } else {
        stringResource(Res.string.home_episode_number, episode)
    }

internal fun HomeContinueWatchingItem.timingSubtitle(): String =
    if (durationMs > 0L) {
        "${positionMs.millisToClockTime()} / ${durationMs.millisToClockTime()}"
    } else {
        positionMs.millisToClockTime()
    }

internal fun HomeContinueWatchingItem.watchProgress(): Float =
    if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)


/** Дата выхода серии под названием карточки; без неё подписи нет. */
internal fun HomeFeedItem.newEpisodeSubtitle(): String? = airedAtSeconds?.formatAirDate()

/** Бейдж с номером вышедшей серии поверх постера: с галочкой, если серия уже просмотрена. */
@Composable
internal fun HomeFeedItem.newEpisodeBadge(): String? =
    episodeNumber?.let { number ->
        val label = if (isWatched) {
            Res.string.home_new_episode_badge_watched
        } else {
            Res.string.home_new_episode_badge
        }
        stringResource(label, number)
    }
