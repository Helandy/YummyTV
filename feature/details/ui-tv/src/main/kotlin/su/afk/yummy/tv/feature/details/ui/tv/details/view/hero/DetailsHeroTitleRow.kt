package su.afk.yummy.tv.feature.details.ui.tv.details.view.hero

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import su.afk.yummy.tv.core.designsystem.components.UserRatingChip
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsHeroTitle

internal data class HeroDescriptionSplit(
    val head: String,
    val tail: String,
)

internal fun splitHeroDescription(
    description: String,
    textMeasurer: TextMeasurer,
    descriptionStyle: TextStyle,
    headSize: IntSize,
    posterBottom: Float,
    descriptionTop: Float,
    paddingPx: Float,
): HeroDescriptionSplit {
    val availableHeight = posterBottom - descriptionTop - 2 * paddingPx
    val textWidth = (headSize.width - 2 * paddingPx).toInt()
    val hasInvalidHeight = availableHeight.isNaN() || availableHeight <= 0f
    val splitIndex = if (description.isEmpty() || textWidth <= 0 || hasInvalidHeight) {
        description.length
    } else {
        val layout = textMeasurer.measure(
            text = description,
            style = descriptionStyle,
            constraints = Constraints(maxWidth = textWidth),
        )
        val fitting = (0 until layout.lineCount).count { layout.getLineBottom(it) <= availableHeight }
        if (fitting <= 0 || fitting >= layout.lineCount) {
            description.length
        } else {
            layout.getLineEnd(fitting - 1)
        }
    }
    return HeroDescriptionSplit(
        head = description.substring(0, splitIndex).trimEnd(),
        tail = description.substring(splitIndex).trimStart(),
    )
}

@Composable
internal fun DetailsHeroTitleRow(
    title: String,
    userRating: Int?,
    titleFontSize: TextUnit,
    titleTailFontSize: TextUnit,
    downFocusRequester: FocusRequester,
    onInfoSelected: () -> Unit,
) {
    val titleFocusRequester = remember { FocusRequester() }
    var titleFocused by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DetailsHeroTitle(
            title = title,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = titleFontSize,
                lineHeight = titleFontSize * 1.1f,
                letterSpacing = (-0.5).sp,
                fontWeight = FontWeight.Bold,
                color = if (titleFocused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            ),
            tailFontSize = titleTailFontSize,
            tailLineHeight = titleTailFontSize * 1.2f,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline()
                .border(
                    width = 2.dp,
                    color = if (titleFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                )
                .focusRequester(titleFocusRequester)
                .focusProperties { down = downFocusRequester }
                .onFocusChanged { fs -> titleFocused = fs.isFocused }
                .clickable(onClick = onInfoSelected)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        userRating?.let { rating ->
            // По первой строке заголовка, а не по центру двух строк.
            UserRatingChip(
                rating = rating,
                textStyle = MaterialTheme.typography.titleMedium,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}
