package su.afk.yummy.tv.feature.library.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_added_date
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_next_episode
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_rating
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_title
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_user_rating
import su.afk.yummy.tv.feature.library.resources.library_mobile_sort_year
import su.afk.yummy.tv.feature.library.resources.library_tab_completed
import su.afk.yummy.tv.feature.library.resources.library_tab_continue_watching
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped
import su.afk.yummy.tv.feature.library.resources.library_tab_favorites
import su.afk.yummy.tv.feature.library.resources.library_tab_history
import su.afk.yummy.tv.feature.library.resources.library_tab_planned
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed
import su.afk.yummy.tv.feature.library.resources.library_tab_watching
@Composable
internal fun LibraryTab.mobileTitle(): String = when (this) {
    LibraryTab.CONTINUE_WATCHING -> stringResource(Res.string.library_tab_continue_watching)
    LibraryTab.HISTORY -> stringResource(Res.string.library_tab_history)
    LibraryTab.FAVORITES -> stringResource(Res.string.library_tab_favorites)
    LibraryTab.WATCHING -> stringResource(Res.string.library_tab_watching)
    LibraryTab.PLANNED -> stringResource(Res.string.library_tab_planned)
    LibraryTab.COMPLETED -> stringResource(Res.string.library_tab_completed)
    LibraryTab.POSTPONED -> stringResource(Res.string.library_tab_postponed)
    LibraryTab.DROPPED -> stringResource(Res.string.library_tab_dropped)
}

@Composable
internal fun LibrarySort.mobileLabel(): String = when (this) {
    LibrarySort.ADDED_DATE -> stringResource(Res.string.library_mobile_sort_added_date)
    LibrarySort.YEAR -> stringResource(Res.string.library_mobile_sort_year)
    LibrarySort.RATING -> stringResource(Res.string.library_mobile_sort_rating)
    LibrarySort.USER_RATING -> stringResource(Res.string.library_mobile_sort_user_rating)
    LibrarySort.TITLE -> stringResource(Res.string.library_mobile_sort_title)
    LibrarySort.NEXT_EPISODE -> stringResource(Res.string.library_mobile_sort_next_episode)
}

internal fun HomeContinueWatchingItem.watchProgress(): Float =
    if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
