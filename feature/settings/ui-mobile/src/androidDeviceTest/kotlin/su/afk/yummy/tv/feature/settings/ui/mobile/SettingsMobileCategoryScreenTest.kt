package su.afk.yummy.tv.feature.settings.ui.mobile

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.R as DesignSystemR
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.titleRes
import su.afk.yummy.tv.feature.settings.model.ReleaseNoteItem
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_analytics_id_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_play_next_episode_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_label
import su.afk.yummy.tv.feature.settings.resources.settings_logs_label
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_floating
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_title
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_label
import su.afk.yummy.tv.feature.settings.resources.settings_version_label
class SettingsMobileCategoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsState.Event>()

    private fun string(res: StringResource, vararg args: Any): String =
        runBlocking { getString(res, *args) }

    private fun string(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun setScreen(category: SettingsCategory, state: SettingsState.State = SettingsState.State()) {
        composeRule.setContent {
            ScreenPreviewTheme {
                SettingsMobileCategoryScreen(
                    category = category,
                    state = state,
                    effect = emptyFlow(),
                    onEvent = { events += it },
                )
            }
        }
    }

    private fun assertTitleIsShown(category: SettingsCategory) {
        setScreen(category)

        composeRule.onNodeWithText(string(category.titleRes)).assertIsDisplayed()
    }

    @Test
    fun generalShowsTitle() = assertTitleIsShown(SettingsCategory.GENERAL)

    @Test
    fun appearanceShowsTitle() = assertTitleIsShown(SettingsCategory.APPEARANCE)

    @Test
    fun playerShowsTitle() = assertTitleIsShown(SettingsCategory.PLAYER)

    @Test
    fun playbackShowsTitle() = assertTitleIsShown(SettingsCategory.PLAYBACK)

    @Test
    fun watchProgressShowsTitle() = assertTitleIsShown(SettingsCategory.WATCH_PROGRESS)

    @Test
    fun subtitlesShowsTitle() = assertTitleIsShown(SettingsCategory.SUBTITLES)

    @Test
    fun storageShowsTitle() = assertTitleIsShown(SettingsCategory.STORAGE)

    @Test
    fun apiShowsTitle() = assertTitleIsShown(SettingsCategory.API)

    @Test
    fun playbackAutoSkipToggleSendsEvent() {
        setScreen(SettingsCategory.PLAYBACK)

        composeRule.onNodeWithText(string(Res.string.settings_auto_skip_label)).performScrollTo().performClick()

        assertTrue(SettingsState.Event.AutoSkipOpeningsEndingsToggled in events)
    }

    @Test
    fun playbackAutoPlayToggleSendsEvent() {
        setScreen(SettingsCategory.PLAYBACK)

        composeRule.onNodeWithText(string(Res.string.settings_auto_play_next_episode_label)).performScrollTo().performClick()

        assertTrue(SettingsState.Event.AutoPlayNextEpisodeToggled in events)
    }

    @Test
    fun appearanceNavigationStylePickerSendsEvent() {
        setScreen(SettingsCategory.APPEARANCE)

        composeRule.onNodeWithText(string(Res.string.settings_mobile_navigation_bar_title)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(Res.string.settings_mobile_navigation_bar_floating)).performClick()

        assertTrue(SettingsState.Event.MobileNavigationBarStyleSelected(MobileNavigationBarStyle.FLOATING) in events)
    }

    @Test
    fun backButtonSendsBackSelected() {
        setScreen(SettingsCategory.GENERAL)

        composeRule.onNodeWithContentDescription(string(DesignSystemR.string.common_back)).performClick()

        assertTrue(SettingsState.Event.BackSelected in events)
    }

    @Test
    fun aboutOffersManualUpdateCheck() {
        setScreen(SettingsCategory.ABOUT)
        composeRule.onNodeWithText(string(Res.string.settings_version_label)).assertIsDisplayed()
        composeRule.onNodeWithTag("settings_check_update").performScrollTo().performClick()
        assertTrue(SettingsState.Event.CheckUpdate in events)
    }

    @Test
    fun generalDoesNotOfferUpdateCheck() {
        setScreen(SettingsCategory.GENERAL)
        composeRule.onNodeWithTag("settings_check_update").assertDoesNotExist()
    }

    @Test
    fun releaseNotesClickRequestsReleaseNotes() {
        setScreen(SettingsCategory.ABOUT)

        composeRule.onNodeWithText(string(Res.string.settings_release_notes_label)).performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(SettingsState.Event.ReleaseNotesRequested in events)
    }

    @Test
    fun releaseNotesLoadMoreRequestsNextPageOnlyOnClick() {
        val notes = ReleaseNotesStatus.Loaded(
            items = persistentListOf(ReleaseNoteItem("1.33", null, "Notes", false, true)),
            nextPage = 2,
        )
        setScreen(SettingsCategory.ABOUT, SettingsState.State(releaseNotes = notes))

        composeRule.onNodeWithText(string(Res.string.settings_release_notes_label)).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(SettingsState.Event.MoreReleaseNotesRequested !in events)
        composeRule.onNodeWithTag("release_notes_more").performScrollTo().performClick()
        assertEquals(1, events.count { it == SettingsState.Event.MoreReleaseNotesRequested })
    }

    @Test
    fun shareLogsRowIsHiddenUntilRecordingEnabled() {
        setScreen(SettingsCategory.ABOUT, SettingsState.State(appLogRecordingEnabled = false))

        composeRule.onNodeWithText(string(Res.string.settings_release_notes_label)).performScrollTo()
        composeRule.onNodeWithText(string(Res.string.settings_logs_label)).assertDoesNotExist()
    }

    @Test
    fun shareLogsRowSendsShareLogsClicked() {
        setScreen(SettingsCategory.ABOUT, SettingsState.State(appLogRecordingEnabled = true))

        composeRule.onNodeWithText(string(Res.string.settings_logs_label)).performScrollTo().performClick()

        assertEquals(listOf<SettingsState.Event>(SettingsState.Event.ShareLogsClicked), events)
    }

    @Test
    fun analyticsIdRowIsShownOnlyWhenIdIsKnown() {
        setScreen(SettingsCategory.ABOUT, SettingsState.State(analyticsDeviceId = "123 456 789"))

        composeRule.onNodeWithText(string(Res.string.settings_analytics_id_label)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("123 456 789").assertIsDisplayed()
    }
}
