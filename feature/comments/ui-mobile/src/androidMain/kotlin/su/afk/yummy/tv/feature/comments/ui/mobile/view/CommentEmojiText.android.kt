package su.afk.yummy.tv.feature.comments.ui.mobile.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import su.afk.yummy.tv.feature.comments.ui.common.android.CommentEmojiText as AndroidCommentEmojiText

@Composable
internal actual fun CommentEmojiText(
    text: String,
    modifier: Modifier,
    style: TextStyle,
    color: Color,
) {
    AndroidCommentEmojiText(text = text, modifier = modifier, style = style, color = color)
}
