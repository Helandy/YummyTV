package su.afk.yummy.tv.feature.glossary.ui.mobile

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.glossary.GlossaryState
import su.afk.yummy.tv.feature.glossary.model.GlossaryCategory
import su.afk.yummy.tv.core.designsystem.R as DesignSystemR
import su.afk.yummy.tv.feature.glossary.resources.Res
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_slang
import su.afk.yummy.tv.feature.glossary.resources.glossary_empty
import su.afk.yummy.tv.feature.glossary.resources.glossary_title
import su.afk.yummy.tv.feature.glossary.resources.glossary_title_term
class GlossaryMobileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<GlossaryState.Event>()

    private fun string(res: StringResource, vararg args: Any): String =
        runBlocking { getString(res, *args) }

    private fun string(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun setScreen(state: GlossaryState.State = GlossaryState.State()) {
        composeRule.setContent {
            ScreenPreviewTheme {
                GlossaryMobileScreen(
                    state = state,
                    effect = emptyFlow(),
                    onEvent = { events += it },
                )
            }
        }
    }

    @Test
    fun showsTitleAndFirstTerm() {
        setScreen()

        composeRule.onNodeWithText(string(Res.string.glossary_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(Res.string.glossary_title_term)).assertIsDisplayed()
    }

    @Test
    fun categoryHeaderClickSendsToggleEvent() {
        setScreen()

        composeRule.onNodeWithText(string(Res.string.glossary_category_slang)).performClick()

        assertEquals(listOf(GlossaryState.Event.CategoryToggled(GlossaryCategory.SLANG)), events)
    }

    @Test
    fun noMatchesShowsEmptyMessage() {
        setScreen(GlossaryState.State(query = "zzzzzz"))

        composeRule.onNodeWithText(string(Res.string.glossary_empty)).assertIsDisplayed()
    }

    @Test
    fun backButtonSendsBackEvent() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(DesignSystemR.string.common_back)).performClick()

        assertEquals(listOf<GlossaryState.Event>(GlossaryState.Event.BackSelected), events)
    }
}
