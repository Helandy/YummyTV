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
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.R as DesignSystemR
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.titleRes
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_title
class SettingsMobileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsState.Event>()

    private fun string(res: StringResource, vararg args: Any): String =
        runBlocking { getString(res, *args) }

    private fun string(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun setScreen(state: SettingsState.State = SettingsState.State()) {
        composeRule.setContent {
            ScreenPreviewTheme {
                SettingsMobileScreen(
                    state = state,
                    effect = emptyFlow(),
                    onEvent = { events += it },
                )
            }
        }
    }

    @Test
    fun showsTitleAndCategories() {
        setScreen()

        composeRule.onNodeWithText(string(Res.string.settings_mobile_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(SettingsCategory.entries.first().titleRes)).assertIsDisplayed()
    }

    @Test
    fun categoryClickSendsCategorySelected() {
        setScreen()
        val category = SettingsCategory.entries.first()

        composeRule.onNodeWithText(string(category.titleRes)).performClick()

        assertEquals(listOf<SettingsState.Event>(SettingsState.Event.CategorySelected(category)), events)
    }

    @Test
    fun backButtonSendsBackSelected() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(DesignSystemR.string.common_back)).performClick()

        assertEquals(listOf<SettingsState.Event>(SettingsState.Event.BackSelected), events)
    }

    @Test
    fun aboutOpensSeparateCategory() {
        setScreen()
        composeRule.onNodeWithTag("settings_category_ABOUT").performScrollTo().performClick()
        assertEquals(listOf<SettingsState.Event>(SettingsState.Event.CategorySelected(SettingsCategory.ABOUT)), events)
        composeRule.onNodeWithTag("settings_check_update").assertDoesNotExist()
    }
}
