package su.afk.yummy.tv.feature.library.ui.desktop

import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryRemoveTarget
import su.afk.yummy.tv.feature.library.model.LibraryTab

/** A confirmation keeps the exact target selected when it was opened. */
internal sealed interface PendingLibraryRemoval {
    val title: String
    val tab: LibraryTab
    val animeId: Int
    fun event(): LibraryState.Event

    data class Continue(val entry: HomeContinueWatchingItem) : PendingLibraryRemoval {
        override val title = entry.animeTitle.ifBlank { entry.episode }
        override val tab = LibraryTab.CONTINUE_WATCHING
        override val animeId = entry.animeId
        override fun event() = LibraryState.Event.RemoveWatchProgress(entry)
    }

    data class Entry(
        override val animeId: Int,
        override val title: String,
        override val tab: LibraryTab,
    ) : PendingLibraryRemoval {
        init {
            require(tab != LibraryTab.CONTINUE_WATCHING && tab != LibraryTab.HISTORY)
        }
        override fun event() = LibraryState.Event.RemoveEntry(
            animeId,
            if (tab == LibraryTab.FAVORITES) LibraryRemoveTarget.FAVORITE else LibraryRemoveTarget.LIST,
        )
    }

    fun isStillApplicable(state: LibraryState.State): Boolean = when {
        state.selectedTab != tab -> false
        this is Continue ->
            animeId !in state.pendingProgressRemovalIds &&
                state.continueWatching.any { it.animeId == animeId }
        else -> animeId !in state.pendingRemovalAnimeIds && state.tabItems[tab].orEmpty().any { it.animeId == animeId }
    }
}
