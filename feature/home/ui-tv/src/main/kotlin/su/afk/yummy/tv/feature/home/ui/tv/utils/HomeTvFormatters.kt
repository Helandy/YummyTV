package su.afk.yummy.tv.feature.home.ui.tv.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.formatting.formatAirDate
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_new_episode_badge
import su.afk.yummy.tv.feature.home.resources.home_new_episode_badge_watched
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
