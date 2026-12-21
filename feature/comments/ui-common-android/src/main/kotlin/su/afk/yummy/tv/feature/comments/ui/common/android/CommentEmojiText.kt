package su.afk.yummy.tv.feature.comments.ui.common.android

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.em
import su.afk.yummy.tv.feature.comments.ui.common.android.R
import su.afk.yummy.tv.feature.comments.utils.findCommentEmoji

private val commentEmojiResources = mapOf(
    "angry" to R.drawable.comment_emoji_angry,
    "butterfly" to R.drawable.comment_emoji_butterfly,
    "capiyummy" to R.drawable.comment_emoji_capiyummy,
    "chill" to R.drawable.comment_emoji_chill,
    "clown" to R.drawable.comment_emoji_clown,
    "cry-new" to R.drawable.comment_emoji_cry_new,
    "cry" to R.drawable.comment_emoji_cry,
    "dislike" to R.drawable.comment_emoji_dislike,
    "editor" to R.drawable.comment_emoji_editor,
    "ghost" to R.drawable.comment_emoji_ghost,
    "heheee" to R.drawable.comment_emoji_heheee,
    "hit" to R.drawable.comment_emoji_hit,
    "huh" to R.drawable.comment_emoji_huh,
    "laught" to R.drawable.comment_emoji_laught,
    "like" to R.drawable.comment_emoji_like,
    "love" to R.drawable.comment_emoji_love,
    "moneeey" to R.drawable.comment_emoji_moneeey,
    "nerd" to R.drawable.comment_emoji_nerd,
    "oh" to R.drawable.comment_emoji_oh,
    "pat" to R.drawable.comment_emoji_pat,
    "popcorn" to R.drawable.comment_emoji_popcorn,
    "reviewer" to R.drawable.comment_emoji_reviewer,
    "shock" to R.drawable.comment_emoji_shock,
    "sleep" to R.drawable.comment_emoji_sleep,
    "spy" to R.drawable.comment_emoji_spy,
    "think-2" to R.drawable.comment_emoji_think_2,
    "think" to R.drawable.comment_emoji_think,
    "tired" to R.drawable.comment_emoji_tired,
    "where" to R.drawable.comment_emoji_where,
    "yeeey" to R.drawable.comment_emoji_yeeey,
    "idk" to R.drawable.comment_emoji_idk,
    "smug" to R.drawable.comment_emoji_smug,
)

/** Текст комментария с локальными смайлами сайта; ввод и отправка текста не изменяются. */
@Composable
fun CommentEmojiText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    color: Color = Color.Unspecified,
) {
    val matches = remember(text) { findCommentEmoji(text, commentEmojiResources.keys) }
    val annotatedText = remember(text, matches) {
        buildAnnotatedString {
            var cursor = 0
            matches.forEach { match ->
                append(text.substring(cursor, match.start))
                appendInlineContent(match.code, match.original)
                cursor = match.endExclusive
            }
            append(text.substring(cursor))
        }
    }
    val inlineContent = remember(matches) {
        matches.map { it.code }.distinct().associateWith { code ->
            InlineTextContent(
                placeholder = Placeholder(
                    width = 1.4.em,
                    height = 1.4.em,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                ),
            ) {
                Image(
                    painter = painterResource(commentEmojiResources.getValue(code)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().testTag("comment_emoji_$code"),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
    Text(
        text = annotatedText,
        modifier = modifier,
        color = color,
        inlineContent = inlineContent,
        style = style,
    )
}
