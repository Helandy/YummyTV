package su.afk.yummy.tv.feature.details.ui.mobile.rating.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.scoreDistributionColor
import su.afk.yummy.tv.core.utils.formatting.toGroupedCount
import su.afk.yummy.tv.domain.account.model.AnimeRatingBucket
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_rating_distribution
import su.afk.yummy.tv.feature.details.resources.details_mobile_rating_empty
import su.afk.yummy.tv.feature.details.resources.details_rating_percent
import kotlin.math.roundToInt

@Composable
internal fun MobileRatingDistribution(
    distribution: List<AnimeRatingBucket>,
    modifier: Modifier = Modifier,
) {
    val total = distribution.sumOf { it.count }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(Res.string.details_mobile_rating_distribution),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (total <= 0) {
            Text(
                text = stringResource(Res.string.details_mobile_rating_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        distribution.sortedByDescending { it.rating }.forEach { bucket ->
            val fraction = bucket.count.toFloat() / total.toFloat()
            MobileRatingDistributionRow(
                bucket = bucket,
                fraction = fraction.coerceIn(0f, 1f),
                count = bucket.count.toGroupedCount(),
            )
        }
    }
}

@Composable
private fun MobileRatingDistributionRow(
    bucket: AnimeRatingBucket,
    fraction: Float,
    count: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = bucket.rating.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.width(20.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .background(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                    RoundedCornerShape(5.dp),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp)
                    .background(scoreDistributionColor(bucket.rating), RoundedCornerShape(5.dp)),
            )
        }
        Text(
            text = count,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp),
        )
        Text(
            text = stringResource(
                Res.string.details_rating_percent,
                (fraction * 100).roundToInt(),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
        )
    }
}
