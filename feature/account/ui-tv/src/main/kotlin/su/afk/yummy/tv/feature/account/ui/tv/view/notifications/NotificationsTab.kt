package su.afk.yummy.tv.feature.account.ui.tv.view.notifications

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications_message
import su.afk.yummy.tv.feature.account.resources.account_delete_all_notifications_title
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read_message
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read_title
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions
import su.afk.yummy.tv.feature.account.resources.account_notifications_empty
import su.afk.yummy.tv.feature.account.ui.tv.account.model.NotificationsTabState
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import su.afk.yummy.tv.feature.account.ui.tv.view.common.EmptyText
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

internal fun LazyListScope.notificationsTabItems(
    notificationsState: NotificationsState.State,
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    mainMenuFocusRequester: FocusRequester?,
    topExitFocusRequester: FocusRequester,
    onTopExit: () -> Boolean,
    onMarkAllRead: (() -> Unit)?,
    markAllReadEnabled: Boolean,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
) {
    val hasCountsOrNotifications =
        notificationsState.notificationCounts.any { it.count > 0 } ||
            notificationsState.notifications.isNotEmpty()
    val hasBulkButtons = hasCountsOrNotifications &&
        (onMarkAllRead != null || notificationsState.notifications.isNotEmpty())
    val firstBulkActionRequester: FocusRequester? = when {
        !hasBulkButtons -> null
        onMarkAllRead != null -> notificationsTabState.focusRequesters.markAllReadFocusRequester
        else -> notificationsTabState.focusRequesters.deleteAllFocusRequester
    }
    val firstNotificationRequester: FocusRequester? =
        if (notificationIds.isNotEmpty()) {
            notificationsTabState.focusRequesters.rowFocusRequester(0, notificationIds.first())
        } else {
            null
        }
    val aboveListFocusRequester =
        firstBulkActionRequester ?: notificationsTabState.focusRequesters.mySubscriptionsFocusRequester
    val aboveListItemIndex = if (hasCountsOrNotifications) {
        notificationsTabState.mySubscriptionsItemIndex + 1
    } else {
        notificationsTabState.mySubscriptionsItemIndex
    }

    item(key = "notifications_subscriptions") {
        NotificationsSubscriptionsItem(
            notificationsTabState = notificationsTabState,
            mainMenuFocusRequester = mainMenuFocusRequester,
            topExitFocusRequester = topExitFocusRequester,
            downTarget = firstBulkActionRequester ?: firstNotificationRequester,
            onTopExit = onTopExit,
            onNotificationsEvent = onNotificationsEvent,
        )
    }

    if (hasCountsOrNotifications) {
        item(key = "notifications_actions") {
            NotificationsBulkActionsItem(
                notificationsState = notificationsState,
                notificationsTabState = notificationsTabState,
                hasBulkButtons = hasBulkButtons,
                mainMenuFocusRequester = mainMenuFocusRequester,
                firstNotificationRequester = firstNotificationRequester,
                onMarkAllRead = onMarkAllRead,
                markAllReadEnabled = markAllReadEnabled,
            )
        }
    }

    if (notificationsState.isNotificationsLoading && notificationsState.notifications.isEmpty()) {
        item(key = "notifications_loading") {
            TvLoadingScreen(modifier = Modifier.height(360.dp))
        }
    } else if (notificationsState.notifications.isEmpty()) {
        item(key = "notifications_empty") {
            // Не фокусируется: подсветки у текста нет, фокус в нём был бы невидим.
            EmptyText(stringResource(Res.string.account_notifications_empty))
        }
    } else {
        itemsIndexed(
            notificationsState.notifications,
            key = { index, item -> lazyKey("notification", item.id, index) },
        ) { index, notification ->
            NotificationsTabRow(
                notificationsTabState = notificationsTabState,
                notificationIds = notificationIds,
                index = index,
                notification = notification,
                expanded = notification.id in notificationsState.expandedNotificationIds,
                mainMenuFocusRequester = mainMenuFocusRequester,
                aboveListFocusRequester = aboveListFocusRequester,
                aboveListItemIndex = aboveListItemIndex,
                onEvent = onNotificationsEvent,
            )
        }
    }
}

@Composable
private fun NotificationsSubscriptionsItem(
    notificationsTabState: NotificationsTabState,
    mainMenuFocusRequester: FocusRequester?,
    topExitFocusRequester: FocusRequester,
    downTarget: FocusRequester?,
    onTopExit: () -> Boolean,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
) {
    AccountAction(
        label = stringResource(Res.string.account_my_subscriptions),
        icon = Icons.Filled.Subscriptions,
        onClick = { onNotificationsEvent(NotificationsState.Event.MySubscriptionsSelected) },
        onDirectionLeft = { notificationsTabState.requestMainMenuFocus(mainMenuFocusRequester) },
        modifier = Modifier
            .fillMaxWidth()
            .tvWholeItemBringIntoView()
            .focusRequester(notificationsTabState.focusRequesters.mySubscriptionsFocusRequester)
            .focusProperties {
                up = topExitFocusRequester
                mainMenuFocusRequester?.let { left = it }
                downTarget?.let { down = it }
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (event.key == Key.DirectionUp) {
                    onTopExit() ||
                        notificationsTabState.requestFocusSafely(topExitFocusRequester)
                } else {
                    false
                }
            },
    )
}

@Composable
private fun NotificationsBulkActionsItem(
    notificationsState: NotificationsState.State,
    notificationsTabState: NotificationsTabState,
    hasBulkButtons: Boolean,
    mainMenuFocusRequester: FocusRequester?,
    firstNotificationRequester: FocusRequester?,
    onMarkAllRead: (() -> Unit)?,
    markAllReadEnabled: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tvWholeItemBringIntoView(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (notificationsState.notificationCounts.any { it.count > 0 }) {
            NotificationTypeBadges(notificationsState.notificationCounts)
        }
        if (hasBulkButtons) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onMarkAllRead != null) {
                    AccountAction(
                        label = stringResource(Res.string.account_mark_all_read),
                        icon = Icons.Filled.DoneAll,
                        onClick = { notificationsTabState.showReadAllConfirm = true },
                        onDirectionLeft = {
                            notificationsTabState.requestMainMenuFocus(mainMenuFocusRequester)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(notificationsTabState.focusRequesters.markAllReadFocusRequester)
                            .focusProperties {
                                up = notificationsTabState.focusRequesters.mySubscriptionsFocusRequester
                                mainMenuFocusRequester?.let { left = it }
                                if (notificationsState.notifications.isNotEmpty()) {
                                    right = notificationsTabState.focusRequesters.deleteAllFocusRequester
                                }
                                firstNotificationRequester?.let { down = it }
                            },
                        enabled = markAllReadEnabled,
                    )
                }
                if (notificationsState.notifications.isNotEmpty()) {
                    AccountAction(
                        label = stringResource(Res.string.account_delete_all_notifications),
                        icon = Icons.Filled.DeleteSweep,
                        onClick = { notificationsTabState.showDeleteAllConfirm = true },
                        onDirectionLeft = if (onMarkAllRead == null) {
                            { notificationsTabState.requestMainMenuFocus(mainMenuFocusRequester) }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(notificationsTabState.focusRequesters.deleteAllFocusRequester)
                            .focusProperties {
                                up = notificationsTabState.focusRequesters.mySubscriptionsFocusRequester
                                if (onMarkAllRead != null) {
                                    left = notificationsTabState.focusRequesters.markAllReadFocusRequester
                                } else {
                                    mainMenuFocusRequester?.let { left = it }
                                }
                                firstNotificationRequester?.let { down = it }
                            },
                        enabled = !notificationsState.isNotificationsLoading,
                    )
                }
            }
        }
    }
}

@Composable
internal fun NotificationsTabOverlays(
    notificationsTabState: NotificationsTabState,
    showOpeningOverlay: Boolean,
    onMarkAllRead: (() -> Unit)?,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
) {
    if (showOpeningOverlay) {
        TvLoadingScreen(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(notificationsTabState.focusRequesters.openingOverlayFocusRequester)
                .onPreviewKeyEvent { true }
                .focusable(),
        )
    }

    if (notificationsTabState.showReadAllConfirm) {
        NotificationsReadAllConfirmTvDialog(
            onConfirm = {
                notificationsTabState.showReadAllConfirm = false
                onMarkAllRead?.invoke()
            },
            onDismiss = { notificationsTabState.showReadAllConfirm = false },
        )
    }

    if (notificationsTabState.showDeleteAllConfirm) {
        NotificationsDeleteAllConfirmTvDialog(
            onConfirm = {
                notificationsTabState.showDeleteAllConfirm = false
                onNotificationsEvent(NotificationsState.Event.AllNotificationsDeleteSelected)
            },
            onDismiss = { notificationsTabState.showDeleteAllConfirm = false },
        )
    }
}

@Composable
private fun NotificationsReadAllConfirmTvDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_mark_all_read_title)) },
        text = { Text(stringResource(Res.string.account_mark_all_read_message)) },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(onClick = onConfirm) {
                Text(stringResource(Res.string.account_mark_all_read))
            }
        },
    )
}

@Composable
private fun NotificationsDeleteAllConfirmTvDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_delete_all_notifications_title)) },
        text = { Text(stringResource(Res.string.account_delete_all_notifications_message)) },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(
                onClick = onConfirm,
                destructive = true,
            ) { Text(stringResource(Res.string.account_delete_all_notifications)) }
        },
    )
}

@TvScreenPreview
@Composable
private fun NotificationsReadAllConfirmTvDialogPreview() = ScreenPreviewTheme {
    NotificationsReadAllConfirmTvDialog(onConfirm = {}, onDismiss = {})
}

@TvScreenPreview
@Composable
private fun NotificationsDeleteAllConfirmTvDialogPreview() = ScreenPreviewTheme {
    NotificationsDeleteAllConfirmTvDialog(onConfirm = {}, onDismiss = {})
}
