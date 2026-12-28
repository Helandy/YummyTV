package su.afk.yummy.tv.feature.player.ui.common.android

import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.feature.player.PlayerSkips
import su.afk.yummy.tv.feature.player.PlayerSourceSelection
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSourceOption
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerEndPromptState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState

class PlayerEndFlowTest : BaseUnitTest() {

    private val completionTracker: PlayerCompletionTracker = mockk(relaxed = true)
    private val reporter: PlayerProgressReporter = mockk(relaxed = true)
    private val events = mutableListOf<PlayerState.Event>()
    private var promptShownCount = 0
    private var actionStartedCount = 0

    @Test
    fun `next button emits controls event when current dubbing has next episode`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = true,
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
        )

        controller.requestNextEpisodeFromControls()

        assertEquals(
            listOf(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls)),
            events,
        )
        assertNull(endFlow.finalEpisodeActionPrompt)
        assertEquals(0, promptShownCount)
        assertEquals(1, actionStartedCount)
    }

    @Test
    fun `next button switches downloaded episode normally when another downloaded episode exists`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                isDownloaded = true,
                hasNextEpisode = true,
                finalEpisodeAction = PlayerFinalEpisodeAction.None,
            ),
        )

        controller.requestNextEpisodeFromControls()

        assertEquals(
            listOf(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls)),
            events,
        )
        assertNull(endFlow.finalEpisodeActionPrompt)
    }

    @Test
    fun `next button emits controls event when next episode exists in another dubbing`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                nextEpisodeDubbing = "AniLibria",
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
        )

        controller.requestNextEpisodeFromControls()

        assertEquals(
            listOf(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls)),
            events,
        )
        assertNull(endFlow.finalEpisodeActionPrompt)
    }

    @Test
    fun `next button opens rate title prompt on final episode`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                nextEpisodeDubbing = null,
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
        )

        controller.requestNextEpisodeFromControls()

        assertEquals(PlayerFinalEpisodeAction.RateTitle, endFlow.finalEpisodeActionPrompt)
        assertNull(endFlow.nextEpisodeUnavailable)
        assertTrue(events.isEmpty())
        assertEquals(1, promptShownCount)
    }

    @Test
    fun `next button opens subscriptions prompt on final episode of ongoing title`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                nextEpisodeDubbing = null,
                finalEpisodeAction = PlayerFinalEpisodeAction.ManageSubscriptions,
            ),
        )

        controller.requestNextEpisodeFromControls()

        assertEquals(PlayerFinalEpisodeAction.ManageSubscriptions, endFlow.finalEpisodeActionPrompt)
        assertTrue(events.isEmpty())
        assertEquals(1, promptShownCount)
    }

    @Test
    fun `next button falls back to controls event when final action is none or loading`() {
        for (action in listOf(PlayerFinalEpisodeAction.None, PlayerFinalEpisodeAction.Loading)) {
            events.clear()
            promptShownCount = 0
            val endFlow = PlayerEndFlowState()
            val controller = createController(
                endFlow = endFlow,
                playback = playbackState(
                    hasNextEpisode = false,
                    nextEpisodeDubbing = null,
                    finalEpisodeAction = action,
                ),
            )

            controller.requestNextEpisodeFromControls()

            assertEquals(
                listOf(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls)),
                events,
            )
            assertNull(endFlow.finalEpisodeActionPrompt)
            assertEquals(0, promptShownCount)
        }
    }

    @Test
    fun `next button is ignored when actions are blocked`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
            blocksActions = { true },
        )

        controller.requestNextEpisodeFromControls()

        assertNull(endFlow.finalEpisodeActionPrompt)
        assertTrue(events.isEmpty())
        assertEquals(0, promptShownCount)
    }

    @Test
    fun `unavailable effect with empty options opens rate title prompt on final episode`() {
        val endFlow = PlayerEndFlowState()
        val info = unavailableInfo(options = emptyList())
        val playback = playbackState(
            hasNextEpisode = false,
            finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
        )

        endFlow.onNextEpisodeUnavailable(info, playback)

        assertEquals(PlayerFinalEpisodeAction.RateTitle, endFlow.finalEpisodeActionPrompt)
        assertNull(endFlow.nextEpisodeUnavailable)
    }

    @Test
    fun `unavailable effect with empty options opens subscriptions prompt on ongoing final episode`() {
        val endFlow = PlayerEndFlowState()
        val info = unavailableInfo(options = emptyList(), canSubscribe = true)
        val playback = playbackState(
            hasNextEpisode = false,
            finalEpisodeAction = PlayerFinalEpisodeAction.ManageSubscriptions,
        )

        endFlow.onNextEpisodeUnavailable(info, playback)

        assertEquals(PlayerFinalEpisodeAction.ManageSubscriptions, endFlow.finalEpisodeActionPrompt)
        assertNull(endFlow.nextEpisodeUnavailable)
    }

    @Test
    fun `unavailable effect with other sources keeps source picker dialog`() {
        val endFlow = PlayerEndFlowState()
        val option = PlayerNextEpisodeSourceOption(
            selection = PlayerSourceSelection(balancerIndex = 1, dubbingIndex = 0, episodeIndex = 12),
            dubbing = "AniLibria",
            views = 100,
            episodeCount = 13,
            sourceNames = "Kodik",
        )
        val info = unavailableInfo(options = listOf(option))
        val playback = playbackState(
            hasNextEpisode = false,
            nextEpisodeDubbing = "AniLibria",
            finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
        )

        endFlow.onNextEpisodeUnavailable(info, playback)

        assertEquals(info, endFlow.nextEpisodeUnavailable)
        assertNull(endFlow.finalEpisodeActionPrompt)
    }

    @Test
    fun `unavailable effect with empty options and no final action keeps unavailable dialog`() {
        val endFlow = PlayerEndFlowState()
        val info = unavailableInfo(options = emptyList())
        val playback = playbackState(
            hasNextEpisode = false,
            finalEpisodeAction = PlayerFinalEpisodeAction.None,
        )

        endFlow.onNextEpisodeUnavailable(info, playback)

        assertEquals(info, endFlow.nextEpisodeUnavailable)
        assertNull(endFlow.finalEpisodeActionPrompt)
    }

    @Test
    fun `episode end shows next prompt when next episode exists in current dubbing`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(hasNextEpisode = true),
        )

        controller.onEpisodeEnd(positionMs = 120_000L, durationMs = 120_000L)

        assertFalse(endFlow.nextEpisodePrompt is PlayerEndPromptState.Hidden)
        assertNull(endFlow.finalEpisodeActionPrompt)
        assertEquals(1, promptShownCount)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `episode end requests sources when next episode exists only in another dubbing`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                nextEpisodeDubbing = "AniLibria",
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
        )

        controller.onEpisodeEnd(positionMs = 120_000L, durationMs = 120_000L)

        assertEquals(
            listOf(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.EpisodeEnd)),
            events,
        )
        assertNull(endFlow.finalEpisodeActionPrompt)
        assertEquals(1, promptShownCount)
    }

    @Test
    fun `episode end opens final episode action prompt when no next episode anywhere`() {
        val endFlow = PlayerEndFlowState()
        val controller = createController(
            endFlow = endFlow,
            playback = playbackState(
                hasNextEpisode = false,
                nextEpisodeDubbing = null,
                finalEpisodeAction = PlayerFinalEpisodeAction.RateTitle,
            ),
        )

        controller.onEpisodeEnd(positionMs = 120_000L, durationMs = 120_000L)

        assertEquals(PlayerFinalEpisodeAction.RateTitle, endFlow.finalEpisodeActionPrompt)
        assertEquals(1, promptShownCount)
        assertTrue(events.isEmpty())
    }

    private fun createController(
        endFlow: PlayerEndFlowState,
        playback: PlayerPlaybackUiState,
        blocksActions: () -> Boolean = { false },
    ): PlayerEpisodeEndController = PlayerEpisodeEndController(
        endFlow = endFlow,
        completionTracker = completionTracker,
        reporter = reporter,
        progress = PlayerPlaybackProgressState(initialPositionMs = 60_000L, initialDurationMs = 120_000L),
        playback = playback,
        autoPlayNextEpisode = false,
        nextEpisodeDelaySeconds = 5,
        onEvent = events::add,
        onPromptShown = { promptShownCount++ },
        blocksActions = blocksActions,
        onActionStarted = { actionStartedCount++ },
    )

    private fun unavailableInfo(
        options: List<PlayerNextEpisodeSourceOption>,
        canSubscribe: Boolean = false,
    ): PlayerNextEpisodeUnavailable = PlayerNextEpisodeUnavailable(
        episodeNumber = 13,
        currentDubbing = "Dream Cast",
        inCurrentDubbing = false,
        options = persistentListOf(*options.toTypedArray()),
        canSubscribe = canSubscribe,
    )

    private fun playbackState(
        hasNextEpisode: Boolean = false,
        nextEpisodeDubbing: String? = null,
        finalEpisodeAction: PlayerFinalEpisodeAction = PlayerFinalEpisodeAction.None,
        isDownloaded: Boolean = false,
    ): PlayerPlaybackUiState = PlayerPlaybackUiState(
        activeIframeUrl = "https://example.com/episode/12",
        activeEpisode = "12",
        activeEpisodeFlags = null,
        activeVideoId = 12,
        activeDubbing = "Dream Cast",
        activeDubbingLabel = "Dream Cast",
        activeBalancerName = "CVH",
        activeBalancerLabel = "CVH",
        isDownloaded = isDownloaded,
        activeScreenshotUrl = "",
        activeSkips = PlayerSkips.Empty,
        hasPrevEpisode = true,
        hasNextEpisode = hasNextEpisode,
        episodes = persistentListOf(),
        currentEpisodeIndex = 0,
        nextEpisodeDubbing = nextEpisodeDubbing,
        finalEpisodeAction = finalEpisodeAction,
        dubbingNames = persistentListOf("Dream Cast"),
        dubbingEpisodeCounts = persistentListOf(12),
        dubbingViews = persistentListOf(0),
        dubbingSourceNames = persistentListOf("CVH"),
        dubbingAvailability = persistentListOf(true),
        currentDubbingIndex = 0,
        balancerNames = persistentListOf("CVH"),
        balancerAvailability = persistentListOf(true),
        balancerExternal = persistentListOf(false),
        currentBalancerIndex = 0,
        qualityLabels = persistentListOf("1080p"),
        activeQuality = "1080p",
        adaptiveQuality = false,
        adaptiveCeilingHeight = 1080,
        adaptiveLimitLabel = null,
        adaptiveLimitBest = true,
        playbackUrl = "https://example.com/stream.m3u8",
        videoHeightCap = null,
        videoHeightPinned = false,
        errorBalancerLabel = null,
        canChangePlayer = false,
        canChangeDubbing = false,
        canChangeQuality = false,
        showRecoveryHint = false,
        errorResumePositionMs = 0L,
    )
}
