package su.afk.yummy.tv.feature.details.ui.desktop.subscriptions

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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_signed_out
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_title_subscriptions_change_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_title_subscriptions_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_title_subscriptions_episodes
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsState

@Composable
fun SubscriptionsDesktopScreen(
    state: SubscriptionsState.State,
    effect: Flow<SubscriptionsState.Effect>,
    onEvent: (SubscriptionsState.Event) -> Unit,
) {
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                onEvent(SubscriptionsState.Event.BackSelected)
            }, modifier = Modifier.testTag("titleSubscriptionsBack")) {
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
                    onEvent(SubscriptionsState.Event.RetrySelected)
                }, modifier = Modifier.testTag("titleSubscriptionsRetry")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
            !state.isSignedIn -> Text(stringResource(Res.string.desktop_subscriptions_signed_out))
            state.subscriptions.isEmpty() -> Text(stringResource(Res.string.desktop_title_subscriptions_empty))
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.mutationFailed) {
                    Text(
                        stringResource(Res.string.desktop_title_subscriptions_change_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(
                        onClick = { onEvent(SubscriptionsState.Event.RetrySelected) },
                        enabled = !state.isMutationInProgress && !state.isLoading,
                        modifier = Modifier.testTag("titleSubscriptionsRefresh"),
                    ) { Text(stringResource(Res.string.desktop_retry)) }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("titleSubscriptionsList"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.subscriptions, key = { it.key }) { option ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = option.isSubscribed,
                                enabled = !state.isMutationInProgress && !state.isLoading && !state.mutationFailed,
                                role = Role.Checkbox,
                                onValueChange = { onEvent(SubscriptionsState.Event.SubscriptionToggled(option.key)) },
                            ).testTag("titleSubscription_${option.key}"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(option.dubbing, style = MaterialTheme.typography.titleMedium)
                                    Text(option.player, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        stringResource(
                                            Res.string.desktop_title_subscriptions_episodes,
                                            option.episodesCount.toString(),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Checkbox(
                                    checked = option.isSubscribed,
                                    onCheckedChange = null,
                                    enabled =
                                    !state.isMutationInProgress && !state.isLoading && !state.mutationFailed,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
