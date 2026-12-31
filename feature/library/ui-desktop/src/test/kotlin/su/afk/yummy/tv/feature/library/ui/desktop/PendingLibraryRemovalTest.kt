package su.afk.yummy.tv.feature.library.ui.desktop

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryRemoveTarget
import su.afk.yummy.tv.feature.library.model.LibraryTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PendingLibraryRemovalTest {
    private val item = LibraryItem(animeId = 7, title = "Title")
    private val entry = HomeContinueWatchingItem(
        animeId = 5, animeTitle = "Anime", description = "", poster = null, videoId = 2,
        episode = "1", episodeUrl = "", positionMs = 0, durationMs = 0, updatedAt = 0,
        playerName = "", dubbing = "", screenshotUrl = "",
    )

    @Test fun `each confirmation carries its exact removal target`() {
        val list = PendingLibraryRemoval.Entry(7, "Title", LibraryTab.WATCHING)
        val favorite = PendingLibraryRemoval.Entry(7, "Title", LibraryTab.FAVORITES)
        assertEquals(LibraryState.Event.RemoveEntry(7, LibraryRemoveTarget.LIST), list.event())
        assertEquals(LibraryState.Event.RemoveEntry(7, LibraryRemoveTarget.FAVORITE), favorite.event())
        assertEquals(LibraryState.Event.RemoveWatchProgress(entry), PendingLibraryRemoval.Continue(entry).event())
        assertFailsWith<IllegalArgumentException> { PendingLibraryRemoval.Entry(7, "Title", LibraryTab.HISTORY) }
    }

    @Test fun `confirmation is disabled if tab or item changed or operation is pending`() {
        val removal = PendingLibraryRemoval.Entry(7, "Title", LibraryTab.WATCHING)
        val state = LibraryState.State(
            selectedTab = LibraryTab.WATCHING,
            tabItems = persistentMapOf(LibraryTab.WATCHING to persistentListOf(item)),
        )
        assertTrue(removal.isStillApplicable(state))
        assertFalse(removal.isStillApplicable(state.copy(selectedTab = LibraryTab.FAVORITES)))
        assertFalse(removal.isStillApplicable(state.copy(tabItems = persistentMapOf())))
        assertFalse(removal.isStillApplicable(state.copy(pendingRemovalAnimeIds = persistentSetOf(7))))
        val progress = PendingLibraryRemoval.Continue(entry)
        val watching = state.copy(
            selectedTab = LibraryTab.CONTINUE_WATCHING,
            continueWatching = persistentListOf(entry),
        )
        assertTrue(progress.isStillApplicable(watching))
        assertFalse(progress.isStillApplicable(watching.copy(pendingProgressRemovalIds = persistentSetOf(5))))
        assertFalse(progress.isStillApplicable(watching.copy(continueWatching = persistentListOf())))
    }
}
