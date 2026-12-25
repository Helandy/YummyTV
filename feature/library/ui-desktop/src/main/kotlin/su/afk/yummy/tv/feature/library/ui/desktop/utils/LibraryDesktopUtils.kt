package su.afk.yummy.tv.feature.library.ui.desktop.utils

import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_history
import su.afk.yummy.tv.core.designsystem.desktop.library_completed
import su.afk.yummy.tv.core.designsystem.desktop.library_dropped
import su.afk.yummy.tv.core.designsystem.desktop.library_favorites
import su.afk.yummy.tv.core.designsystem.desktop.library_planned
import su.afk.yummy.tv.core.designsystem.desktop.library_postponed
import su.afk.yummy.tv.core.designsystem.desktop.library_sort_added
import su.afk.yummy.tv.core.designsystem.desktop.library_sort_rating
import su.afk.yummy.tv.core.designsystem.desktop.library_sort_title
import su.afk.yummy.tv.core.designsystem.desktop.library_watching
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.domain.library.model.LibraryList
import su.afk.yummy.tv.feature.library.model.LibraryTab

internal fun LibraryTab.accentColor(): Color = when (this) {
    LibraryTab.WATCHING -> YummySemanticColors.StatusWatching
    LibraryTab.PLANNED -> YummySemanticColors.StatusPlanned
    LibraryTab.COMPLETED -> YummySemanticColors.StatusCompleted
    LibraryTab.POSTPONED -> YummySemanticColors.StatusPostponed
    LibraryTab.DROPPED -> YummySemanticColors.StatusDropped
    LibraryTab.FAVORITES -> YummySemanticColors.StatusFavorite
    LibraryTab.CONTINUE_WATCHING, LibraryTab.HISTORY -> YummySemanticColors.StatusWatching
}

internal fun LibraryTab.labelRes(): StringResource = when (this) {
    LibraryTab.WATCHING -> Res.string.library_watching
    LibraryTab.PLANNED -> Res.string.library_planned
    LibraryTab.COMPLETED -> Res.string.library_completed
    LibraryTab.DROPPED -> Res.string.library_dropped
    LibraryTab.POSTPONED -> Res.string.library_postponed
    LibraryTab.FAVORITES -> Res.string.library_favorites
    LibraryTab.CONTINUE_WATCHING -> Res.string.desktop_continue_watching
    LibraryTab.HISTORY -> Res.string.desktop_history
}

internal fun LibraryList.labelRes(): StringResource = when (this) {
    LibraryList.Watching -> Res.string.library_watching
    LibraryList.Planned -> Res.string.library_planned
    LibraryList.Completed -> Res.string.library_completed
    LibraryList.Dropped -> Res.string.library_dropped
    LibraryList.Postponed -> Res.string.library_postponed
    LibraryList.Favorites -> Res.string.library_favorites
}

internal fun LibrarySort.labelRes(): StringResource = when (this) {
    LibrarySort.ADDED_DATE -> Res.string.library_sort_added
    LibrarySort.TITLE -> Res.string.library_sort_title
    LibrarySort.RATING -> Res.string.library_sort_rating
    else -> Res.string.library_sort_added
}
