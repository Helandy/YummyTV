package su.afk.yummy.tv.feature.details.ui.mobile.subscriptions

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_explanation_episode_push

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.NotificationPermissionGateHost
import su.afk.yummy.tv.core.designsystem.mobile.rememberNotificationPermissionGate
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.details.ui.mobile.subscriptions.view.SubscriptionMobileRow
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_subscriptions
import su.afk.yummy.tv.feature.details.resources.details_subscriptions_empty
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsMobileScreen(
    state: SubscriptionsState.State,
    effect: Flow<SubscriptionsState.Effect>,
    onEvent: (SubscriptionsState.Event) -> Unit,
) {
    val notificationPermissionGate = rememberNotificationPermissionGate()
    BaseBottomSheet(
        onDismissRequest = { onEvent(SubscriptionsState.Event.BackSelected) },
        title = stringResource(Res.string.details_subscriptions),
    ) {
        when {
            state.isLoading && state.subscriptions.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                YummyLoadingIndicator()
            }

            state.error != null && state.subscriptions.isEmpty() -> MobileMessage(
                title = state.error?.asString().orEmpty(),
                icon = Icons.Filled.Warning,
                actionLabel = stringResource(DesignSystemRes.string.common_retry),
                onAction = { onEvent(SubscriptionsState.Event.RetrySelected) },
                fillMaxSize = false,
            )

            state.subscriptions.isEmpty() -> MobileMessage(
                title = stringResource(Res.string.details_subscriptions_empty),
                fillMaxSize = false,
            )

            else -> LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.subscriptions, key = { it.key }) { option ->
                    SubscriptionMobileRow(
                        option = option,
                        onClick = {
                            val toggle = SubscriptionsState.Event.SubscriptionToggled(option.key)
                            // Разрешение спрашиваем в момент ценности — при подписке, не при отписке.
                            if (option.isSubscribed) {
                                onEvent(toggle)
                            } else {
                                notificationPermissionGate { onEvent(toggle) }
                            }
                        },
                    )
                }
            }
        }
    }

    NotificationPermissionGateHost(
        state = notificationPermissionGate,
        permissionWasRequested = state.notificationPermissionRequested,
        onPermissionRequested = { onEvent(SubscriptionsState.Event.NotificationPermissionRequested) },
        explanation = stringResource(DesignSystemRes.string.notification_permission_explanation_episode_push),
    )
}
