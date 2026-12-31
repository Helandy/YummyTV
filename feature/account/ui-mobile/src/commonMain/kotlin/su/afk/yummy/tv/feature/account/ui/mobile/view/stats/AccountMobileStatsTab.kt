package su.afk.yummy.tv.feature.account.ui.mobile.view.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserStats
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_stats_empty
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileEmptyText
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileLoadingIndicator

@Composable
internal fun AccountMobileStatsTab(
    profileSummary: UserProfileSummary?,
    stats: UserStats?,
    isLoading: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            isLoading && stats == null && profileSummary == null -> AccountMobileLoadingIndicator()
            stats == null && profileSummary == null -> AccountMobileEmptyText(
                stringResource(Res.string.account_stats_empty),
            )
            else -> AccountMobileStatsContent(
                profileSummary = profileSummary,
                stats = stats,
                isStatsLoading = isLoading,
            )
        }
    }
}
