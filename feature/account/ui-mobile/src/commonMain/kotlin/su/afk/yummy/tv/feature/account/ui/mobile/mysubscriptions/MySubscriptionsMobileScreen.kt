package su.afk.yummy.tv.feature.account.ui.mobile.mysubscriptions

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry

import su.afk.yummy.tv.core.designsystem.motion.listItemMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.domain.account.model.SubscriptionKeys
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.accountErrorMessage
import su.afk.yummy.tv.feature.account.ui.mobile.mysubscriptions.view.MySubscriptionMobileRow
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions_empty
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MySubscriptionsMobileScreen(
    state: MySubscriptionsState.State,
    effect: Flow<MySubscriptionsState.Effect>,
    onEvent: (MySubscriptionsState.Event) -> Unit,
) {
    LaunchedEffect(Unit) { onEvent(MySubscriptionsState.Event.ScreenShown) }

    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.account_my_subscriptions),
                onBack = { onEvent(MySubscriptionsState.Event.BackSelected) },
            )
        },
    ) {
        when {
            state.isLoading && state.subscriptions.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                YummyLoadingIndicator()
            }

            state.error != null -> MobileMessage(
                title = state.error.accountErrorMessage().orEmpty(),
                icon = Icons.Filled.Warning,
                actionLabel = stringResource(CoreRes.string.common_retry),
                onAction = { onEvent(MySubscriptionsState.Event.RetrySelected) },
            )

            state.subscriptions.isEmpty() -> MobileMessage(
                title = stringResource(Res.string.account_my_subscriptions_empty),
                icon = Icons.Filled.Notifications,
            )

            else -> LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    state.subscriptions,
                    key = { SubscriptionKeys.animePlayerKey(it.animeId, it.playerId, it.player) },
                ) { subscription ->
                    MySubscriptionMobileRow(
                        subscription = subscription,
                        modifier = listItemMotion(),
                        onClick = {
                            onEvent(
                                MySubscriptionsState.Event.SubscriptionSelected(subscription.animeId),
                            )
                        },
                    )
                }
            }
        }
    }
}
