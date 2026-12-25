package su.afk.yummy.tv.feature.comments.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

@Composable
internal actual fun CommentEmojiText(
    text: String,
    modifier: Modifier,
    style: TextStyle,
    color: Color,
) {
    Text(text = text, modifier = modifier, style = style, color = color)
}
