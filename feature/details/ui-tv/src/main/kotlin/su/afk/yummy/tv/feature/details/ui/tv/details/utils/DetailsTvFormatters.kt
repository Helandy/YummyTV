package su.afk.yummy.tv.feature.details.ui.tv.details.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_library_list_completed
import su.afk.yummy.tv.feature.details.resources.details_library_list_dropped
import su.afk.yummy.tv.feature.details.resources.details_library_list_planned
import su.afk.yummy.tv.feature.details.resources.details_library_list_postponed
import su.afk.yummy.tv.feature.details.resources.details_library_list_watching
@Composable
internal fun UserAnimeList.label(): String = stringResource(
    when (this) {
        UserAnimeList.WATCHING -> Res.string.details_library_list_watching
        UserAnimeList.PLANNED -> Res.string.details_library_list_planned
        UserAnimeList.COMPLETED -> Res.string.details_library_list_completed
        UserAnimeList.POSTPONED -> Res.string.details_library_list_postponed
        UserAnimeList.DROPPED -> Res.string.details_library_list_dropped
    },
)
