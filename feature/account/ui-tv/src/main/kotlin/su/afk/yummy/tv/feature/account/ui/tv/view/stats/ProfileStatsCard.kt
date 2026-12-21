package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.account.ui.tv.account.model.ProfileStatsChartType
import su.afk.yummy.tv.feature.account.ui.tv.account.model.ProfileStatsPageModel
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_percent_full
import su.afk.yummy.tv.feature.account.ui.tv.utils.PROFILE_STATS_BODY_HEIGHT_DP
import su.afk.yummy.tv.feature.account.ui.tv.utils.totalLabel
import su.afk.yummy.tv.feature.account.ui.common.android.utils.positiveValueSum
import su.afk.yummy.tv.feature.account.ui.tv.view.common.profileTileVisual

@Composable
internal fun ProfileStatsCard(
    page: ProfileStatsPageModel,
    focused: Boolean,
    modifier: Modifier = Modifier,
) {
    val positiveSlices = remember(page.slices) { page.slices.filter { it.value > 0L } }
    val totalValue = remember(positiveSlices) { positiveSlices.positiveValueSum() }
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .profileTileVisual(
                focused = focused,
                shape = shape,
                focusedScale = 1.015f,
                unfocusedContainerAlpha = 0.055f,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = page.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = page.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (totalValue <= 0L) {
            ProfileStatsEmptyState(modifier = Modifier.height(PROFILE_STATS_BODY_HEIGHT_DP.dp))
        } else if (page.chartType == ProfileStatsChartType.HISTOGRAM) {
            ProfileRatingsChart(slices = page.slices)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                ProfileStatsDonutChart(
                    slices = positiveSlices,
                    totalLabel = page.valueType.totalLabel(totalValue),
                    percentLabel = stringResource(Res.string.account_profile_percent_full),
                )
                ProfileStatsLegend(
                    slices = page.slices,
                    valueType = page.valueType,
                    columns = page.legendColumns,
                    modifier = Modifier
                        .weight(1f)
                        .height(PROFILE_STATS_BODY_HEIGHT_DP.dp),
                )
            }
        }
    }
}
