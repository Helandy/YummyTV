package su.afk.yummy.tv.feature.home.ui.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.ui.desktop.mapper.toHomeNotice

class HomeNoticeTest {
    @Test fun actionsCorrespondToTheSpecificItem() {
        val removal = HomeState.Effect.ShowContinueWatchingUndo(UiText.Plain("removed"), 4).toHomeNotice(1)!!
        assertEquals(HomeState.Event.ContinueWatchingRemoveUndone(4), removal.undo)
        assertTrue(removal.canUndo(setOf(4)))
        assertFalse(removal.canUndo(emptySet()))
        assertFalse(removal.canUndo(setOf(5)))
        val recommendation = HomeState.Effect.ShowRecommendationUndo(UiText.Plain("hidden"), 7).toHomeNotice(2)!!
        assertEquals(HomeState.Event.RecommendationRestoreRequested(7), recommendation.undo)
        assertTrue(recommendation.canUndo(emptySet()))
    }

    @Test fun toastHasNoUndoAndUnimplementedOpenUriIsNotMisleading() {
        assertFalse(HomeState.Effect.ShowToast(UiText.Plain("error")).toHomeNotice(3)!!.canUndo(emptySet()))
        assertNull(HomeState.Effect.OpenUri("https://example.org").toHomeNotice(4))
    }
}
