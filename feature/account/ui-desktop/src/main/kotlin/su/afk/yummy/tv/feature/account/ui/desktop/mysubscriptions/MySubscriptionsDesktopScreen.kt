package su.afk.yummy.tv.feature.account.ui.desktop.mysubscriptions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_player
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_player_unknown
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_signed_out
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.domain.account.model.SubscriptionKeys
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState

@Composable
fun MySubscriptionsDesktopScreen(
    state: MySubscriptionsState.State,
    effect: Flow<MySubscriptionsState.Effect>,
    onEvent: (MySubscriptionsState.Event) -> Unit,
) {
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                onEvent(MySubscriptionsState.Event.BackSelected)
            }, modifier = Modifier.testTag("subscriptionsBack")) {
                Text(stringResource(Res.string.desktop_back))
            }
            Text(stringResource(Res.string.desktop_subscriptions_title), style = MaterialTheme.typography.headlineSmall)
        }
    }) {
        when {
            state.isLoading && state.subscriptions.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.error != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.desktop_subscriptions_error))
                Button(onClick = {
                    onEvent(MySubscriptionsState.Event.RetrySelected)
                }, modifier = Modifier.testTag("subscriptionsRetry")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
            !state.isSignedIn -> Text(stringResource(Res.string.desktop_subscriptions_signed_out))
            state.subscriptions.isEmpty() -> Text(stringResource(Res.string.desktop_subscriptions_empty))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("subscriptionsList"),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.subscriptions, key = {
                    SubscriptionKeys.animePlayerKey(it.animeId, it.playerId, it.player)
                }) { subscription ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onEvent(MySubscriptionsState.Event.SubscriptionSelected(subscription.animeId))
                        }.testTag("subscription_${subscription.animeId}"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(subscription.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                subscription.player.takeIf { it.isNotBlank() }?.let {
                                    stringResource(Res.string.desktop_subscriptions_player, it)
                                } ?: stringResource(Res.string.desktop_subscriptions_player_unknown),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}
