package su.afk.yummy.tv.feature.account.ui.mobile.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalDecorationsEnabled
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalThemeOverride
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.mobile.account.view.AccountMobileHeader

class ChristmasTreeAlignmentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun treeBaseFollowsRegistrationDate() {
        setProfile(nickname = "Nick", about = "")
        assertTreeAlignedWithRegistration()
    }

    @Test
    fun treeFollowsRegistrationWithWrappedNicknameAndDoesNotFollowAbout() {
        setProfile(nickname = "LongNicknameThatWrapsOntoSeveralLines", about = "Описание профиля ".repeat(8))
        assertTreeAlignedWithRegistration()
    }

    @Test
    fun treeHasFallbackPositionWhenRegistrationDateIsMissing() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalSeasonalThemeOverride provides SeasonalTheme.NEW_YEAR,
                LocalSeasonalDecorationsEnabled provides true,
            ) {
                ScreenPreviewTheme {
                    Box {
                        AccountMobileHeader(
                            state = AccountState.State(nickname = "Nick"),
                            profileSummary = null,
                            onEditClick = {},
                            onLogoutClick = {},
                            modifier = Modifier.width(360.dp),
                        )
                    }
                }
            }
        }
        val identity = composeRule.onNodeWithTag("mobile_profile_identity_column").fetchSemanticsNode().boundsInRoot
        val tree = composeRule.onNodeWithTag("mobile_profile_christmas_tree").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("mobile_profile_registration").assertDoesNotExist()
        assertTrue(identity.right <= tree.left)
        assertTrue(tree.top > identity.top)
    }

    private fun assertTreeAlignedWithRegistration() {
        val identity = composeRule.onNodeWithTag("mobile_profile_identity_column").fetchSemanticsNode().boundsInRoot
        val tree = composeRule.onNodeWithTag("mobile_profile_christmas_tree").fetchSemanticsNode().boundsInRoot
        val registration = composeRule.onNodeWithTag("mobile_profile_registration").fetchSemanticsNode().boundsInRoot
        val base = tree.top + tree.height * 394f / 420f
        val belowDate = with(composeRule.density) { 4.dp.toPx() }
        assertTrue(identity.right <= tree.left)
        assertEquals(registration.bottom + belowDate, base, 2f)
    }

    private fun setProfile(nickname: String, about: String) {
        val summary = UserProfileSummary(
            userId = 1,
            nickname = nickname,
            registerDateSeconds = 1_700_000_000L,
            about = about,
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalSeasonalThemeOverride provides SeasonalTheme.NEW_YEAR,
                LocalSeasonalDecorationsEnabled provides true,
            ) {
                ScreenPreviewTheme {
                    Box {
                        AccountMobileHeader(
                            state = AccountState.State(nickname = nickname),
                            profileSummary = summary,
                            onEditClick = {},
                            onLogoutClick = {},
                            modifier = Modifier.width(360.dp),
                        )
                    }
                }
            }
        }
    }
}
