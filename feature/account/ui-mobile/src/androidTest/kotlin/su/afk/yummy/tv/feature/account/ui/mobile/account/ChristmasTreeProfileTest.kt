package su.afk.yummy.tv.feature.account.ui.mobile.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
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
import su.afk.yummy.tv.feature.account.ui.mobile.account.view.AccountMobileHeader

class ChristmasTreeProfileTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longNicknameWrapsWithoutCoveringTree() {
        setHeader(width = 320, season = SeasonalTheme.NEW_YEAR)

        val identity = composeRule.onNodeWithTag("mobile_profile_identity_column").fetchSemanticsNode().boundsInRoot
        val tree = composeRule.onNodeWithTag("mobile_profile_christmas_tree").fetchSemanticsNode().boundsInRoot
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(LONG_NICKNAME).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(layouts)
        }
        assertTrue(identity.right <= tree.left)
        assertTrue(layouts.single().lineCount > 1)
        assertFalse(layouts.single().hasVisualOverflow)
    }

    @Test
    fun treeIsHiddenWhenSpaceIsTooNarrow() {
        setHeader(width = 220, season = SeasonalTheme.NEW_YEAR)
        composeRule.onNodeWithTag("mobile_profile_christmas_tree").assertDoesNotExist()
        composeRule.onNodeWithText(LONG_NICKNAME).assertExists()
    }

    @Test
    fun treeIsHiddenOutsideNewYearAndWhenDecorationsAreDisabled() {
        setHeader(width = 320, season = SeasonalTheme.HALLOWEEN)
        composeRule.onNodeWithTag("mobile_profile_christmas_tree").assertDoesNotExist()
    }

    @Test
    fun disabledDecorationsHideTreeEvenWithNewYearOverride() {
        setHeader(width = 320, season = SeasonalTheme.NEW_YEAR, decorationsEnabled = false)
        composeRule.onNodeWithTag("mobile_profile_christmas_tree").assertDoesNotExist()
    }

    private fun setHeader(width: Int, season: SeasonalTheme, decorationsEnabled: Boolean = true) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalSeasonalThemeOverride provides season,
                LocalSeasonalDecorationsEnabled provides decorationsEnabled,
            ) {
                ScreenPreviewTheme {
                    Box {
                        AccountMobileHeader(
                            state = AccountState.State(nickname = LONG_NICKNAME),
                            profileSummary = null,
                            onEditClick = {},
                            onLogoutClick = {},
                            modifier = Modifier.width(width.dp),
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
