package su.afk.yummy.tv.feature.account.ui.mobile.view.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.AccountMobileProfileStatsChartType
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.AccountMobileProfileStatsPageModel
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.PROFILE_STATS_BODY_HEIGHT_DP
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.totalLabel
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_percent_full
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.ui.common.android.utils.positiveValueSum

@Composable
internal fun AccountMobileProfileStatsPage(
    page: AccountMobileProfileStatsPageModel,
    modifier: Modifier = Modifier,
) {
    val positiveSlices = remember(page.slices) { page.slices.filter { it.value > 0L } }
    val totalValue = remember(positiveSlices) { positiveSlices.positiveValueSum() }
    Column(
        modifier = modifier.fillMaxWidth(),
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
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (page.slices.isEmpty()) {
            AccountMobileProfileStatsEmptyState()
        } else if (page.chartType == AccountMobileProfileStatsChartType.HISTOGRAM) {
            if (totalValue <= 0L) {
                AccountMobileProfileStatsEmptyState()
            } else {
                AccountMobileProfileRatingsChart(slices = page.slices)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccountMobileProfileStatsDonutChart(
                    slices = positiveSlices,
                    totalLabel = page.valueType.totalLabel(totalValue),
                    percentLabel = stringResource(Res.string.account_profile_percent_full),
                )
                AccountMobileProfileStatsLegend(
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
