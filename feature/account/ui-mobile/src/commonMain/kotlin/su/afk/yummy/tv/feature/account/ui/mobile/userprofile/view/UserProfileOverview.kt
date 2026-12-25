package su.afk.yummy.tv.feature.account.ui.mobile.userprofile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileLoadingIndicator
import su.afk.yummy.tv.feature.account.ui.mobile.view.stats.AccountMobileStatsTab
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_load_error
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState

@Composable
internal fun UserProfileOverview(
    state: UserProfileState.State,
    onEvent: (UserProfileState.Event) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            state.isOverviewLoading && state.profile == null && state.stats == null ->
                AccountMobileLoadingIndicator()

            state.overviewError && state.profile == null && state.stats == null ->
                UserProfileMessage(
                    text = stringResource(Res.string.user_profile_load_error),
                    action = stringResource(CoreRes.string.common_retry),
                    onAction = { onEvent(UserProfileState.Event.RetryOverviewSelected) },
                )

            else -> AccountMobileStatsTab(
                profileSummary = state.profile,
                stats = state.stats,
                isLoading = state.isOverviewLoading,
            )
        }
        if (state.userId > 0) {
            UserProfileCommentsSection(comments = state.comments, onEvent = onEvent)
        }
    }
}
