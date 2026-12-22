package su.afk.yummy.tv.feature.library.ui.tv.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_tab_completed
import su.afk.yummy.tv.feature.library.resources.library_tab_completed_short
import su.afk.yummy.tv.feature.library.resources.library_tab_continue_watching
import su.afk.yummy.tv.feature.library.resources.library_tab_continue_watching_short
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped_short
import su.afk.yummy.tv.feature.library.resources.library_tab_favorites
import su.afk.yummy.tv.feature.library.resources.library_tab_favorites_short
import su.afk.yummy.tv.feature.library.resources.library_tab_history
import su.afk.yummy.tv.feature.library.resources.library_tab_history_short
import su.afk.yummy.tv.feature.library.resources.library_tab_planned
import su.afk.yummy.tv.feature.library.resources.library_tab_planned_short
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed_short
import su.afk.yummy.tv.feature.library.resources.library_tab_watching
import su.afk.yummy.tv.feature.library.resources.library_tab_watching_short
@Composable
internal fun LibraryTab.label(): String = stringResource(
    when (this) {
        LibraryTab.CONTINUE_WATCHING -> Res.string.library_tab_continue_watching
        LibraryTab.HISTORY -> Res.string.library_tab_history
        LibraryTab.FAVORITES -> Res.string.library_tab_favorites
        LibraryTab.WATCHING -> Res.string.library_tab_watching
        LibraryTab.PLANNED -> Res.string.library_tab_planned
        LibraryTab.COMPLETED -> Res.string.library_tab_completed
        LibraryTab.POSTPONED -> Res.string.library_tab_postponed
        LibraryTab.DROPPED -> Res.string.library_tab_dropped
    },
)

@Composable
internal fun LibraryTab.shortLabel(): String = stringResource(
    when (this) {
        LibraryTab.CONTINUE_WATCHING -> Res.string.library_tab_continue_watching_short
        LibraryTab.HISTORY -> Res.string.library_tab_history_short
        LibraryTab.FAVORITES -> Res.string.library_tab_favorites_short
        LibraryTab.WATCHING -> Res.string.library_tab_watching_short
        LibraryTab.PLANNED -> Res.string.library_tab_planned_short
        LibraryTab.COMPLETED -> Res.string.library_tab_completed_short
        LibraryTab.POSTPONED -> Res.string.library_tab_postponed_short
        LibraryTab.DROPPED -> Res.string.library_tab_dropped_short
    },
)
