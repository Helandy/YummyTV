package su.afk.yummy.tv.feature.account.ui.tv.view.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.model.hasOpenAction
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.ui.tv.account.model.NotificationsTabState

/** One row in the notifications list: wires [NotificationRow]'s focus/click plumbing to [notificationsTabState]. */
@Composable
internal fun NotificationsTabRow(
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    index: Int,
    notification: ProfileNotification,
    expanded: Boolean,
    mainMenuFocusRequester: FocusRequester?,
    aboveListFocusRequester: FocusRequester,
    aboveListItemIndex: Int,
    onEvent: (NotificationsState.Event) -> Unit,
) {
    val rowFocusRequester = notificationsTabState.focusRequesters.rowFocusRequester(index, notification.id)
    val readFocusRequester = notificationsTabState.focusRequesters.readFocusRequester(notification.id)
    val deleteFocusRequester = notificationsTabState.focusRequesters.deleteFocusRequester(notification.id)
    val firstActionFocusRequester = readFocusRequester.takeIf { !notification.viewed } ?: deleteFocusRequester
    var rowIsFocused by remember(notification.id) { mutableStateOf(false) }
    val openRequester = remember(notification.id) { FocusRequester() }
    val showOpenButton = expanded && notification.hasOpenAction
    val linkRequesters = remember(notification.id, notification.links.size) {
        List(notification.links.size) { FocusRequester() }
    }
    val firstLinkRequester = linkRequesters.firstOrNull().takeIf { expanded }
    val firstExpandedChildRequester: FocusRequester? = when {
        showOpenButton -> openRequester
        firstLinkRequester != null -> firstLinkRequester
        else -> null
    }

    fun previous(): FocusRequester? = notificationsTabState.previousVerticalFocusRequester(
        index = index,
        notificationIds = notificationIds,
        aboveListFocusRequester = aboveListFocusRequester,
    )

    fun next(): FocusRequester? = notificationsTabState.nextVerticalFocusRequester(index, notificationIds)

    fun downFromRow(): Boolean = if (firstExpandedChildRequester != null) {
        notificationsTabState.requestFocusSafely(firstExpandedChildRequester)
    } else {
        notificationsTabState.requestNotificationFocus(index + 1, notificationIds)
    }

    fun upFromRow(): Boolean = notificationsTabState.requestPreviousNotificationFocus(
        index = index,
        notificationIds = notificationIds,
        aboveListFocusRequester = aboveListFocusRequester,
        aboveListItemIndex = aboveListItemIndex,
    )

    val deleteLeftTarget = readFocusRequester.takeIf { !notification.viewed } ?: rowFocusRequester

    NotificationRow(
        notification = notification,
        onClick = {
            notificationsTabState.handleNotificationFocus(index, notificationIds)
            onEvent(NotificationsState.Event.NotificationExpandToggled(notification.id))
        },
        onOpen = {
            notificationsTabState.handleNotificationFocus(index, notificationIds)
            notificationsTabState.beginOpeningNotification(notification.id)
            onEvent(NotificationsState.Event.NotificationSelected(notification.id))
        },
        openModifier = Modifier.notificationOpenButtonModifier(
            notificationsTabState = notificationsTabState,
            notificationIds = notificationIds,
            index = index,
            openRequester = openRequester,
            rowFocusRequester = rowFocusRequester,
            firstLinkRequester = firstLinkRequester,
            nextRequester = ::next,
        ),
        expanded = expanded,
        onLinkClick = { slug ->
            notificationsTabState.handleNotificationFocus(index, notificationIds)
            notificationsTabState.beginOpeningNotification(notification.id)
            onEvent(NotificationsState.Event.NotificationLinkSelected(notification.id, slug))
        },
        linkModifier = { linkIndex ->
            Modifier.notificationLinkItemModifier(
                notificationsTabState = notificationsTabState,
                notificationIds = notificationIds,
                index = index,
                linkIndex = linkIndex,
                linkRequesters = linkRequesters,
                showOpenButton = showOpenButton,
                openRequester = openRequester,
                rowFocusRequester = rowFocusRequester,
                nextRequester = ::next,
            )
        },
        onRead = {
            notificationsTabState.pendingFocus.beginPendingReadFocus(notification.id)
            notificationsTabState.requestDeleteFocus(index, notificationIds)
            onEvent(NotificationsState.Event.NotificationReadSelected(notification.id))
        },
        onDelete = {
            notificationsTabState.pendingFocus.beginPendingDeleteFocus(notification.id, index)
            val immediateTarget = if (index < notificationIds.lastIndex) index + 1 else index - 1
            if (immediateTarget >= 0) {
                notificationsTabState.requestNotificationFocus(immediateTarget, notificationIds)
            } else {
                notificationsTabState.requestEmptyOrTopFocus()
            }
            onEvent(NotificationsState.Event.NotificationDeleteSelected(notification.id))
        },
        onReadDirectionRight = {
            notificationsTabState.requestDeleteFocus(index, notificationIds)
            true
        },
        onDeleteDirectionLeft = {
            notificationsTabState.handleNotificationFocus(index, notificationIds)
            notificationsTabState.requestFocusSafely(deleteLeftTarget)
            true
        },
        modifier = Modifier.notificationRowRootModifier(
            notificationsTabState = notificationsTabState,
            notificationIds = notificationIds,
            index = index,
            viewed = notification.viewed,
            rowFocusRequester = rowFocusRequester,
            mainMenuFocusRequester = mainMenuFocusRequester,
            firstActionFocusRequester = firstActionFocusRequester,
            firstExpandedChildRequester = firstExpandedChildRequester,
            previousRequester = ::previous,
            nextRequester = ::next,
            isRowFocused = { rowIsFocused },
            onRowFocusedChanged = { rowIsFocused = it },
            onUp = ::upFromRow,
            onDown = ::downFromRow,
        ),
        readModifier = Modifier.notificationActionButtonModifier(
            notificationsTabState = notificationsTabState,
            notificationIds = notificationIds,
            index = index,
            selfRequester = readFocusRequester,
            leftRequester = rowFocusRequester,
            rightRequester = deleteFocusRequester,
            firstExpandedChildRequester = firstExpandedChildRequester,
            previousRequester = ::previous,
            nextRequester = ::next,
            onRightKey = {
                notificationsTabState.requestDeleteFocus(index, notificationIds)
                true
            },
            onUp = ::upFromRow,
            onDown = ::downFromRow,
        ),
        deleteModifier = Modifier.notificationActionButtonModifier(
            notificationsTabState = notificationsTabState,
            notificationIds = notificationIds,
            index = index,
            selfRequester = deleteFocusRequester,
            leftRequester = deleteLeftTarget,
            rightRequester = null,
            firstExpandedChildRequester = firstExpandedChildRequester,
            previousRequester = ::previous,
            nextRequester = ::next,
            onRightKey = null,
            onUp = ::upFromRow,
            onDown = ::downFromRow,
        ),
    )
}
