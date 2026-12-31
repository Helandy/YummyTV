package su.afk.yummy.tv.feature.account.ui.desktop.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.domain.account.model.commentSubjectTitle
import su.afk.yummy.tv.domain.account.model.isExpandable
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications_message
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications_title
import su.afk.yummy.tv.feature.account.resources.account_delete_notification
import su.afk.yummy.tv.feature.account.resources.account_error_load_notifications_failed
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read_message
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read_title
import su.afk.yummy.tv.feature.account.resources.account_mark_read
import su.afk.yummy.tv.feature.account.resources.account_notification_collapse
import su.afk.yummy.tv.feature.account.resources.account_notification_expand
import su.afk.yummy.tv.feature.account.resources.account_notifications_empty
import su.afk.yummy.tv.feature.account.resources.account_notifications_load_more
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
import su.afk.yummy.tv.feature.account.ui.desktop.notifications.model.ConfirmAction
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun AccountNotificationsDesktopScreen(
    state: NotificationsState.State,
    effect: Flow<NotificationsState.Effect>,
    onEvent: (NotificationsState.Event) -> Unit,
) {
    var confirmAction by remember { mutableStateOf<ConfirmAction?>(null) }
    LaunchedEffect(Unit) { onEvent(NotificationsState.Event.ScreenShown) }

    BaseDesktopScreen(
        isLoading = state.isNotificationsLoading && state.notifications.isEmpty(),
        isEmpty = !state.isNotificationsLoading && state.notifications.isEmpty() && state.error == null,
        error = if (state.error != null &&
            state.notifications.isEmpty()
        ) {
            stringResource(Res.string.account_error_load_notifications_failed)
        } else {
            null
        },
        onRetry = { onEvent(NotificationsState.Event.RefreshSelected) },
        emptyContent = { Text(stringResource(Res.string.account_notifications_empty)) },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = {
                        onEvent(NotificationsState.Event.BackSelected)
                    }, modifier = Modifier.testTag("accountNotificationsBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(
                        stringResource(Res.string.account_tab_notifications),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("${state.unreadNotificationCount}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onEvent(NotificationsState.Event.MySubscriptionsSelected)
                    }, modifier = Modifier.testTag("accountNotificationSubscriptions")) {
                        Text(stringResource(DesktopRes.string.desktop_subscriptions_title))
                    }
                    OutlinedButton(
                        onClick = { confirmAction = ConfirmAction.MarkAllRead },
                        enabled = state.notifications.any { !it.viewed },
                        modifier = Modifier.testTag("markAllNotificationsRead"),
                    ) { Text(stringResource(Res.string.account_mark_all_read)) }
                    OutlinedButton(
                        onClick = { confirmAction = ConfirmAction.DeleteAll },
                        enabled = state.notifications.isNotEmpty(),
                        modifier = Modifier.testTag("deleteAllNotifications"),
                    ) { Text(stringResource(Res.string.account_delete_all_notifications)) }
                }
            }
            if (state.error != null && state.notifications.isNotEmpty()) {
                Text(
                    stringResource(Res.string.account_error_load_notifications_failed),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.notifications, key = { it.id }) { notification ->
                val expanded = notification.id in state.expandedNotificationIds
                Surface(
                    color = if (notification.viewed) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("accountNotification_${notification.id}"),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                onEvent(NotificationsState.Event.NotificationSelected(notification.id))
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    notification.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (notification.viewed) FontWeight.Normal else FontWeight.SemiBold,
                                )
                                notification.commentSubjectTitle?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (notification.isExpandable) {
                                TextButton(onClick = {
                                    onEvent(NotificationsState.Event.NotificationExpandToggled(notification.id))
                                }) {
                                    Text(
                                        stringResource(
                                            if (expanded) {
                                                Res.string.account_notification_collapse
                                            } else {
                                                Res.string.account_notification_expand
                                            },
                                        ),
                                    )
                                }
                            }
                        }
                        if (expanded && notification.text.isNotBlank()) Text(notification.text)
                        if (expanded) {
                            notification.links.forEach { link ->
                                TextButton(onClick = {
                                    onEvent(
                                        NotificationsState.Event.NotificationLinkSelected(notification.id, link.slug),
                                    )
                                }) { Text(link.label) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!notification.viewed) {
                                TextButton(onClick = {
                                    onEvent(NotificationsState.Event.NotificationReadSelected(notification.id))
                                }, modifier = Modifier.testTag("markNotificationRead_${notification.id}")) {
                                    Text(stringResource(Res.string.account_mark_read))
                                }
                            }
                            TextButton(onClick = {
                                onEvent(NotificationsState.Event.NotificationDeleteSelected(notification.id))
                            }, modifier = Modifier.testTag("deleteNotification_${notification.id}")) {
                                Text(stringResource(Res.string.account_delete_notification))
                            }
                        }
                    }
                }
            }
            if (state.isNotificationsLoadingMore) {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp), strokeWidth = 2.dp)
                }
            } else if (state.hasMoreNotifications) {
                item {
                    TextButton(onClick = {
                        onEvent(NotificationsState.Event.NotificationsLoadMoreSelected)
                    }, modifier = Modifier.testTag("loadMoreNotifications")) {
                        Text(stringResource(Res.string.account_notifications_load_more))
                    }
                }
            }
        }
    }

    confirmAction?.let { action ->
        val isDelete = action == ConfirmAction.DeleteAll
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = {
                Text(
                    stringResource(
                        if (isDelete) {
                            Res.string.account_delete_all_notifications_title
                        } else {
                            Res.string.account_mark_all_read_title
                        },
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (isDelete) {
                            Res.string.account_delete_all_notifications_message
                        } else {
                            Res.string.account_mark_all_read_message
                        },
                    ),
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirmAction = null
                    onEvent(
                        if (isDelete) {
                            NotificationsState.Event.AllNotificationsDeleteSelected
                        } else {
                            NotificationsState.Event.AllNotificationsReadSelected
                        },
                    )
                }, modifier = Modifier.testTag("confirmNotificationBulkAction")) {
                    Text(
                        stringResource(
                            if (isDelete) {
                                Res.string.account_delete_all_notifications
                            } else {
                                Res.string.account_mark_all_read
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text(stringResource(DesktopRes.string.desktop_back)) }
            },
        )
    }
}
