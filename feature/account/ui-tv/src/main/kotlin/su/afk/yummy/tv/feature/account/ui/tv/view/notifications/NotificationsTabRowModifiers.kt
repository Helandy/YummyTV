package su.afk.yummy.tv.feature.account.ui.tv.view.notifications

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import su.afk.yummy.tv.feature.account.ui.tv.account.model.NotificationsTabState

internal fun Modifier.notificationOpenButtonModifier(
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    index: Int,
    openRequester: FocusRequester,
    rowFocusRequester: FocusRequester,
    firstLinkRequester: FocusRequester?,
    nextRequester: () -> FocusRequester?,
): Modifier = focusRequester(openRequester)
    .focusProperties {
        left = rowFocusRequester
        up = rowFocusRequester
        if (firstLinkRequester != null) down = firstLinkRequester else nextRequester()?.let { down = it }
    }
    .onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionLeft, Key.DirectionUp -> notificationsTabState.requestFocusSafely(rowFocusRequester)
            Key.DirectionRight -> true
            Key.DirectionDown -> if (firstLinkRequester != null) {
                notificationsTabState.requestFocusSafely(firstLinkRequester)
            } else {
                notificationsTabState.requestNotificationFocus(index + 1, notificationIds)
            }

            else -> false
        }
    }
    .onFocusChanged { if (it.isFocused) notificationsTabState.handleNotificationFocus(index, notificationIds) }

internal fun Modifier.notificationLinkItemModifier(
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    index: Int,
    linkIndex: Int,
    linkRequesters: List<FocusRequester>,
    showOpenButton: Boolean,
    openRequester: FocusRequester,
    rowFocusRequester: FocusRequester,
    nextRequester: () -> FocusRequester?,
): Modifier {
    val lastLink = linkRequesters.lastIndex
    val upTarget = when {
        linkIndex > 0 -> linkRequesters[linkIndex - 1]
        showOpenButton -> openRequester
        else -> rowFocusRequester
    }
    return focusRequester(linkRequesters[linkIndex])
        .focusProperties {
            left = rowFocusRequester
            up = upTarget
            if (linkIndex < lastLink) down = linkRequesters[linkIndex + 1] else nextRequester()?.let { down = it }
        }
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionLeft -> notificationsTabState.requestFocusSafely(rowFocusRequester)
                Key.DirectionRight -> true
                Key.DirectionUp -> notificationsTabState.requestFocusSafely(upTarget)
                Key.DirectionDown -> if (linkIndex < lastLink) {
                    notificationsTabState.requestFocusSafely(linkRequesters[linkIndex + 1])
                } else {
                    notificationsTabState.requestNotificationFocus(index + 1, notificationIds)
                }

                else -> false
            }
        }
        .onFocusChanged { if (it.isFocused) notificationsTabState.handleNotificationFocus(index, notificationIds) }
}

internal fun Modifier.notificationRowRootModifier(
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    index: Int,
    viewed: Boolean,
    rowFocusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    firstActionFocusRequester: FocusRequester,
    firstExpandedChildRequester: FocusRequester?,
    previousRequester: () -> FocusRequester?,
    nextRequester: () -> FocusRequester?,
    isRowFocused: () -> Boolean,
    onRowFocusedChanged: (Boolean) -> Unit,
    onUp: () -> Boolean,
    onDown: () -> Boolean,
): Modifier = focusRequester(rowFocusRequester)
    .focusProperties {
        mainMenuFocusRequester?.let { left = it }
        previousRequester()?.let { up = it }
        if (firstExpandedChildRequester != null) {
            down = firstExpandedChildRequester
        } else {
            nextRequester()?.let { down = it }
        }
        right = firstActionFocusRequester
    }
    .onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || !isRowFocused()) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionLeft -> notificationsTabState.requestMainMenuFocus(mainMenuFocusRequester)
            Key.DirectionRight -> {
                if (viewed) {
                    notificationsTabState.requestDeleteFocus(index, notificationIds)
                } else {
                    notificationsTabState.requestFocusSafely(firstActionFocusRequester)
                }
                true
            }

            // Превью-событие строки приходит раньше, чем у вложенных кнопок
            // (ссылки, «Открыть», «Прочитать», «Удалить») — их стрелки обрабатывают они сами.
            Key.DirectionDown -> onDown()
            Key.DirectionUp -> onUp()
            else -> false
        }
    }
    .onFocusChanged {
        onRowFocusedChanged(it.isFocused)
        if (it.isFocused) notificationsTabState.handleNotificationFocus(index, notificationIds)
    }

internal fun Modifier.notificationActionButtonModifier(
    notificationsTabState: NotificationsTabState,
    notificationIds: List<Int>,
    index: Int,
    selfRequester: FocusRequester,
    leftRequester: FocusRequester,
    rightRequester: FocusRequester?,
    firstExpandedChildRequester: FocusRequester?,
    previousRequester: () -> FocusRequester?,
    nextRequester: () -> FocusRequester?,
    onRightKey: (() -> Boolean)?,
    onUp: () -> Boolean,
    onDown: () -> Boolean,
): Modifier = focusRequester(selfRequester)
    .focusProperties {
        left = leftRequester
        rightRequester?.let { right = it }
        previousRequester()?.let { up = it }
        if (firstExpandedChildRequester != null) {
            down = firstExpandedChildRequester
        } else {
            nextRequester()?.let { down = it }
        }
    }
    .onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionLeft -> {
                notificationsTabState.requestFocusSafely(leftRequester)
                true
            }

            Key.DirectionRight -> onRightKey?.invoke() ?: false
            Key.DirectionDown -> onDown()
            Key.DirectionUp -> onUp()
            else -> false
        }
    }
    .onFocusChanged { if (it.isFocused) notificationsTabState.handleNotificationFocus(index, notificationIds) }
