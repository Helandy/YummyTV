package su.afk.yummy.tv.feature.account.mobile.view.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserStats
import su.afk.yummy.tv.feature.account.presentation.R
import su.afk.yummy.tv.feature.account.mobile.view.common.AccountMobileEmptyText
import su.afk.yummy.tv.feature.account.mobile.view.common.AccountMobileLoadingIndicator

@Composable
internal fun AccountMobileStatsTab(
    profileSummary: UserProfileSummary?,
    stats: UserStats?,
    isLoading: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            isLoading && stats == null && profileSummary == null -> AccountMobileLoadingIndicator()
            stats == null && profileSummary == null -> AccountMobileEmptyText(stringResource(R.string.account_stats_empty))
            else -> AccountMobileStatsContent(
                profileSummary = profileSummary,
                stats = stats,
                isStatsLoading = isLoading,
            )
        }
    }
}
