package su.afk.yummy.tv.feature.account.ui.tv.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalDecorationsEnabled
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalThemeOverride
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.tv.view.hub.AccountHeader

class ChristmasTreeTvProfileTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longNicknameAndActionDoNotOverlapTree() {
        setHeader(width = 700, season = SeasonalTheme.NEW_YEAR)
        val identity = composeRule.onNodeWithTag("tv_profile_identity_column").fetchSemanticsNode().boundsInRoot
        val tree = composeRule.onNodeWithTag("tv_profile_christmas_tree").fetchSemanticsNode().boundsInRoot
        val action = composeRule.onNodeWithTag("tv_account_logout").fetchSemanticsNode().boundsInRoot
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(LONG_NICKNAME).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(layouts)
        }
        assertTrue(identity.right <= tree.left)
        assertTrue(tree.right <= action.left)
        assertTrue(layouts.single().lineCount > 1)
        assertFalse(layouts.single().hasVisualOverflow)
    }

    @Test
    fun treeIsHiddenOnNarrowHeader() {
        setHeader(width = 400, season = SeasonalTheme.NEW_YEAR)
        composeRule.onNodeWithTag("tv_profile_christmas_tree").assertDoesNotExist()
    }

    @Test
    fun treeIsHiddenOutsideNewYear() {
        setHeader(width = 700, season = SeasonalTheme.NONE)
        composeRule.onNodeWithTag("tv_profile_christmas_tree").assertDoesNotExist()
    }

    private fun setHeader(
        width: Int,
        season: SeasonalTheme,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalSeasonalThemeOverride provides season,
                LocalSeasonalDecorationsEnabled provides true,
            ) {
                ScreenPreviewTheme {
                    Box {
                        AccountHeader(
                            state = AccountState.State(nickname = LONG_NICKNAME),
                            onEvent = {},
                            modifier = Modifier.requiredWidth(width.dp),
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val LONG_NICKNAME = "AReallyLongNicknameWithoutSpacesThatMustWrapWithoutOverlappingTheTree"
    }
}
