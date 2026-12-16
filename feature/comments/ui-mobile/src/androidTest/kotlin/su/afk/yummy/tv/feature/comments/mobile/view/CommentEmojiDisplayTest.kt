package su.afk.yummy.tv.feature.comments.mobile.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_spoiler_hidden
import su.afk.yummy.tv.feature.comments.resources.comments_spoiler_title
class CommentEmojiDisplayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsCustomEmojiInlineAndKeepsUnknownAndUnicodeText() {
        composeRule.setContent {
            ScreenPreviewTheme {
                CommentBodyText("Автор явно ненавидит романтику :oh: :unknown: 😄")
            }
        }

        composeRule.onNodeWithTag("comment_emoji_oh", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(":unknown:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("😄", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("comment_emoji_unknown", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun spoilerEmojiAppearsOnlyAfterOpening() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val spoilerTitle = context.getString(Res.string.comments_spoiler_title)
        val hiddenTitle = context.getString(Res.string.comments_spoiler_hidden, spoilerTitle)
        composeRule.setContent {
            ScreenPreviewTheme {
                CommentBodyText("[спойлер]Текст :oh:[/спойлер]")
            }
        }

        composeRule.onNodeWithTag("comment_emoji_oh", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(hiddenTitle).performClick()
        composeRule.onNodeWithTag("comment_emoji_oh", useUnmergedTree = true).assertIsDisplayed()
    }
}
