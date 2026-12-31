package su.afk.yummy.tv.feature.details.ui.tv.rating.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun RatingSummaryPill(
    label: String,
    accentColor: Color? = null,
    accentIcon: ImageVector? = null,
    compact: Boolean = false,
    highlight: String? = null,
) {
    val background = accentColor?.copy(alpha = 0.18f)
        ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Row(
        modifier = Modifier
            .background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (accentColor != null && accentIcon != null) {
            Icon(
                imageVector = accentIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        } else if (accentColor != null) {
            Spacer(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Spacer(Modifier.width(8.dp))
        }
        val highlightColor = MaterialTheme.colorScheme.primary
        val text = remember(label, highlight, highlightColor) {
            buildAnnotatedString {
                append(label)
                val start = highlight?.let { label.lastIndexOf(it) } ?: -1
                if (start >= 0) {
                    addStyle(
                        SpanStyle(
                            color = highlightColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                        ),
                        start,
                        start + highlight!!.length,
                    )
                }
            }
        }
        Text(
            text = text,
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
