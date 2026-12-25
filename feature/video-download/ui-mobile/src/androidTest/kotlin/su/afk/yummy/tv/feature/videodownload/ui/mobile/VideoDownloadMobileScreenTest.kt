package su.afk.yummy.tv.feature.videodownload.ui.mobile

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.feature.videodownload.VideoDownloadState
import su.afk.yummy.tv.feature.videodownload.mapper.toGroups
import su.afk.yummy.tv.feature.videodownload.model.VideoDownloadGroup
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem as DownloadItem
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_delete_confirm_title
import su.afk.yummy.tv.feature.videodownload.resources.video_download_empty
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_actions
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_delete_confirm_title
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_delete_downloaded
import su.afk.yummy.tv.feature.videodownload.resources.video_download_mobile_title
import su.afk.yummy.tv.feature.videodownload.resources.video_download_pause_all
import su.afk.yummy.tv.feature.videodownload.resources.video_download_resume_all
import su.afk.yummy.tv.core.designsystem.R as DesignSystemR

class VideoDownloadMobileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<VideoDownloadState.Event>()

    private fun item(
        status: VideoDownloadStatus,
        id: Long = 8L,
        episode: String = "3",
    ) = VideoDownloadItem(
        id = id,
        animeId = 44,
        animeTitle = "Скачанное аниме",
        posterUrl = "",
        episode = episode,
        videoId = 1,
        playerName = "Kodik",
        playerId = 1,
        dubbing = "AniDub",
        iframeUrl = "",
        screenshotUrl = "",
        qualityLabel = "720p",
        streamUrl = "",
        headers = emptyMap(),
        cacheKey = "key",
        cacheKeyScheme = VideoDownloadCacheKeyScheme.Namespaced,
        status = status,
        progress = 0.4f,
        bytesDownloaded = 1_000_000L,
        totalBytes = 5_000_000L,
        errorMessage = null,
        exportStatus = VideoExportStatus.Idle,
        exportProgress = 0f,
        exportDirectoryUri = null,
        exportedFileUri = null,
        exportErrorMessage = null,
        createdAt = 0L,
        updatedAt = 0L,
    )

    private fun string(res: StringResource, vararg args: Any): String =
        runBlocking { getString(res, *args) }

    private fun string(id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun stateOf(
        vararg items: VideoDownloadItem,
        expanded: Boolean = true,
        pendingDeleteItem: VideoDownloadItem? = null,
        pendingDeleteGroup: VideoDownloadGroup<DownloadItem>? = null,
    ): VideoDownloadState.State {
        val groups = items.toList().toGroups()
        return VideoDownloadState.State(
            items = persistentListOf(*items),
            groups = groups,
            expandedGroupKeys = if (expanded) groups.map { it.key }.toPersistentSet() else persistentSetOf(),
            pendingDeleteItem = pendingDeleteItem,
            pendingDeleteGroup = pendingDeleteGroup,
        )
    }

    private fun setScreen(state: VideoDownloadState.State) {
        composeRule.setContent {
            ScreenPreviewTheme {
                VideoDownloadMobileScreen(
                    state = state,
                    effect = emptyFlow(),
                    onEvent = { events += it },
                )
            }
        }
    }

    @Test
    fun emptyListShowsTitleAndMessage() {
        setScreen(VideoDownloadState.State())

        composeRule.onNodeWithText(string(Res.string.video_download_mobile_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(Res.string.video_download_empty)).assertIsDisplayed()
    }

    @Test
    fun itemIsShownAndClickSendsItemSelected() {
        setScreen(stateOf(item(VideoDownloadStatus.Downloaded)))

        composeRule.onNodeWithText("Скачанное аниме").assertIsDisplayed()
        composeRule.onNodeWithText("AniDub").performClick()

        assertTrue(VideoDownloadState.Event.ItemSelected(8L) in events)
    }

    @Test
    fun collapsedGroupHidesEpisodesAndHeaderClickTogglesIt() {
        setScreen(stateOf(item(VideoDownloadStatus.Downloaded), expanded = false))

        composeRule.onNodeWithText("AniDub").assertDoesNotExist()
        composeRule.onNodeWithText("Скачанное аниме").performClick()

        assertTrue(VideoDownloadState.Event.GroupToggled("anime:44") in events)
    }

    @Test
    fun downloadingItemShowsPauseAllAndSendsEvent() {
        setScreen(stateOf(item(VideoDownloadStatus.Downloading)))

        composeRule.onNodeWithContentDescription(string(Res.string.video_download_pause_all)).performClick()

        assertTrue(VideoDownloadState.Event.PauseAllSelected in events)
    }

    @Test
    fun pausedItemDoesNotOfferPauseAll() {
        setScreen(stateOf(item(VideoDownloadStatus.Paused)))

        composeRule.onNodeWithContentDescription(string(Res.string.video_download_pause_all)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(string(Res.string.video_download_resume_all)).assertIsDisplayed()
    }

    @Test
    fun deleteDialogConfirmSendsDeleteConfirmed() {
        val downloaded = item(VideoDownloadStatus.Downloaded)
        setScreen(stateOf(downloaded, pendingDeleteItem = downloaded))

        composeRule.onNodeWithText(string(Res.string.video_download_delete_confirm_title, "3")).assertIsDisplayed()
        composeRule.onNodeWithText(string(DesignSystemR.string.common_delete)).performClick()

        assertTrue(VideoDownloadState.Event.DeleteConfirmed in events)
    }

    @Test
    fun deleteDialogCancelSendsDeleteDismissed() {
        val downloaded = item(VideoDownloadStatus.Downloaded)
        setScreen(stateOf(downloaded, pendingDeleteItem = downloaded))

        composeRule.onNodeWithText(string(DesignSystemR.string.common_cancel)).performClick()

        assertTrue(VideoDownloadState.Event.DeleteDismissed in events)
    }

    @Test
    fun backButtonSendsBackSelected() {
        setScreen(VideoDownloadState.State())

        composeRule.onNodeWithContentDescription(string(DesignSystemR.string.common_back)).performClick()

        assertTrue(VideoDownloadState.Event.BackSelected in events)
    }

    @Test
    fun failedItemShowsInlineErrorBannerAndDismissSendsEvent() {
        val failed = item(VideoDownloadStatus.Failed).copy(errorMessage = "refreshReason=Preflight; refreshFailed=Blocked")
        setScreen(stateOf(failed))

        composeRule.onNodeWithText("refreshReason=Preflight; refreshFailed=Blocked").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(DesignSystemR.string.common_dismiss_error)).performClick()

        assertTrue(VideoDownloadState.Event.DismissErrorSelected(8L) in events)
    }

    @Test
    fun groupMenuWithDownloadedShowsDeleteItemAndSendsEvent() {
        setScreen(
            stateOf(
                item(VideoDownloadStatus.Downloaded, id = 1L, episode = "1"),
                item(VideoDownloadStatus.Downloading, id = 2L, episode = "2"),
                expanded = false,
            ),
        )

        composeRule.onNodeWithContentDescription(string(Res.string.video_download_group_actions)).performClick()
        composeRule.onNodeWithText(string(Res.string.video_download_group_delete_downloaded, 1))
            .assertIsDisplayed()
            .performClick()

        assertTrue(VideoDownloadState.Event.DeleteGroupSelected("anime:44") in events)
    }

    @Test
    fun groupMenuWithoutDownloadedHidesDeleteItem() {
        setScreen(
            stateOf(
                item(VideoDownloadStatus.Downloading, id = 1L, episode = "1"),
                item(VideoDownloadStatus.Paused, id = 2L, episode = "2"),
                expanded = false,
            ),
        )

        composeRule.onNodeWithContentDescription(string(Res.string.video_download_group_actions)).performClick()
        composeRule.onNodeWithText(string(Res.string.video_download_group_delete_downloaded, 0))
            .assertDoesNotExist()
        composeRule.onNodeWithText(string(Res.string.video_download_group_delete_downloaded, 2))
            .assertDoesNotExist()
    }

    @Test
    fun groupDeleteDialogConfirmSendsDeleteGroupConfirmed() {
        val downloaded = item(VideoDownloadStatus.Downloaded)
        val group = listOf(downloaded).toGroups().first()
        setScreen(stateOf(downloaded, pendingDeleteGroup = group))

        composeRule.onNodeWithText(string(Res.string.video_download_group_delete_confirm_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(DesignSystemR.string.common_delete)).performClick()

        assertTrue(VideoDownloadState.Event.DeleteGroupConfirmed in events)
    }

    @Test
    fun groupDeleteDialogCancelSendsDeleteGroupDismissed() {
        val downloaded = item(VideoDownloadStatus.Downloaded)
        val group = listOf(downloaded).toGroups().first()
        setScreen(stateOf(downloaded, pendingDeleteGroup = group))

        composeRule.onNodeWithText(string(DesignSystemR.string.common_cancel)).performClick()

        assertTrue(VideoDownloadState.Event.DeleteGroupDismissed in events)
    }
}
