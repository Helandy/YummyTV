package su.afk.yummy.tv.feature.account.ui.tv.mysubscriptions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.tv.TvStateContent
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions_empty
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions_signed_out
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.ui.tv.mysubscriptions.view.MySubscriptionsGrid
import su.afk.yummy.tv.feature.account.ui.tv.utils.accountErrorMessage

@Composable
fun MySubscriptionsTvScreen(
    state: MySubscriptionsState.State,
    effect: Flow<MySubscriptionsState.Effect>,
    onEvent: (MySubscriptionsState.Event) -> Unit,
) {
    LaunchedEffect(Unit) { onEvent(MySubscriptionsState.Event.ScreenShown) }

    TvStateContent(
        isLoading = state.isLoading && state.subscriptions.isEmpty(),
        error = state.error.accountErrorMessage(),
        empty = state.subscriptions.isEmpty(),
        emptyText = stringResource(
            if (state.isSignedIn) {
                Res.string.account_my_subscriptions_empty
            } else {
                Res.string.account_my_subscriptions_signed_out
            },
        ),
        onRetry = { onEvent(MySubscriptionsState.Event.RetrySelected) },
    ) {
        MySubscriptionsGrid(state = state, onEvent = onEvent)
    }
}
