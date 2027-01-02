package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.toRatingTextColor
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.theme.tabularNumerals
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ExternalRatingLabel

@Composable
internal fun RatingLabel(
    rating: ExternalRatingLabel,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text = rating.label,
        modifier = if (onClick != null) {
            Modifier
                .tvFocusableClick(
                    onClick = onClick,
                    shape = RoundedCornerShape(6.dp),
                    focusedScale = 1.08f,
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
        } else {
            Modifier
        },
        style = MaterialTheme.typography.labelMedium.tabularNumerals(),
        maxLines = 1,
        color = rating.rating.toRatingTextColor(),
    )
}
