@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.domain.account.model.ratingsByValue
import su.afk.yummy.tv.domain.account.model.topGenres
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_stats_empty
import su.afk.yummy.tv.feature.account.ui.tv.view.common.EmptyText

internal fun LazyListScope.statsTabItems(
    state: AccountState.State,
    profileOverviewFocusRequester: FocusRequester,
    topExitFocusRequester: FocusRequester,
    onTopExit: () -> Boolean,
) {
    val stats = state.stats
    val profileSummary = state.profileSummary

    if (state.isStatsLoading && stats == null && profileSummary == null) {
        item(key = "stats_loading") { TvLoadingScreen(modifier = Modifier.height(360.dp)) }
        return
    }
    if (stats == null && profileSummary == null) {
        item(key = "stats_empty") { EmptyText(stringResource(Res.string.account_stats_empty)) }
        return
    }
    if (profileSummary != null) {
        item(key = "stats_overview") {
            AccountProfileOverviewPanel(
                summary = profileSummary,
                stats = stats,
                activityFocusRequester = profileOverviewFocusRequester,
                topExitFocusRequester = topExitFocusRequester,
                onTopExit = onTopExit,
            )
        }
    } else if (stats != null && !stats.isEmpty()) {
        item(key = "stats_lists") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                stats.lists.forEach { ListStatCard(it) }
            }
        }
    }
    if (stats == null || stats.isEmpty()) return
    if (profileSummary == null && stats.genres.isNotEmpty()) {
        item(key = "stats_genres") { GenreStats(stats.topGenres) }
    }
    if (profileSummary == null && stats.ratings.isNotEmpty()) {
        item(key = "stats_ratings") { RatingStats(stats.ratingsByValue) }
    }
}
