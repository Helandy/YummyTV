package su.afk.yummy.tv.feature.account.ui.tv.account.model

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.TvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyListKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.account.ui.tv.view.hub.AccountHubPanel

/**
 * Owns D-pad focus routing/restoration for the TV notifications list inside the unified
 * AccountHubPanel LazyColumn: in-flight mark-read/delete/open operations waiting for their target
 * to reflect in [NotificationsState.State.notifications], and off-screen scroll/focus fallback.
 */
@Stable
internal class NotificationsTabState(
    private val scope: CoroutineScope,
    val listState: LazyListState,
    val focusRestoreState: TvLazyFocusRestoreState<Int>,
    val pendingFocus: NotificationsPendingFocus,
) {
    val focusRequesters = NotificationsFocusRequesters()

    /** Updated by AccountHubPanel to match the current LazyColumn item index of notification row 0. */
    var notificationsStartIndex: Int = 3

    /** Updated by AccountHubPanel to match the current LazyColumn item index of "My Subscriptions". */
    var mySubscriptionsItemIndex: Int = 2

    var suppressNotificationFocusUpdates by mutableStateOf(false)
        private set
    var showOpeningOverlayImmediately by mutableStateOf(false)
        private set
    var showDeleteAllConfirm by mutableStateOf(false)
    var showReadAllConfirm by mutableStateOf(false)

    private var focusMoveJob: Job? = null
    private var restoreFocusJob: Job? = null

    val openNotificationRequest: PendingNotificationOpenRequest?
        get() = pendingFocus.openNotificationRequest

    // ---------------- open-notification flow ----------------

    fun beginOpeningNotification(notificationId: Int) {
        pendingFocus.beginOpenRequest(notificationId)
        suppressNotificationFocusUpdates = true
        showOpeningOverlayImmediately = true
    }

    fun clearOpenNotificationRequest() {
        pendingFocus.clearOpenRequest()
        suppressNotificationFocusUpdates = false
    }

    fun clearShowOpeningOverlayImmediately() {
        showOpeningOverlayImmediately = false
    }

    // ---------------- vertical D-pad neighbors ----------------

    fun previousVerticalFocusRequester(
        index: Int,
        notificationIds: List<Int>,
        aboveListFocusRequester: FocusRequester,
    ): FocusRequester? = when {
        index == 0 -> aboveListFocusRequester
        index > 0 -> focusRequesters.rowFocusRequester(index - 1, notificationIds[index - 1])
        else -> null
    }

    fun nextVerticalFocusRequester(
        index: Int,
        notificationIds: List<Int>,
    ): FocusRequester? = if (index <
        notificationIds.lastIndex
    ) {
        focusRequesters.rowFocusRequester(index + 1, notificationIds[index + 1])
    } else {
        null
    }

    // ---------------- focus request/scroll orchestration ----------------

    fun requestFocusSafely(focusRequester: FocusRequester): Boolean = runCatching {
        focusRequester.requestFocus()
    }.getOrDefault(false)

    private fun notificationItemIndex(index: Int): Int = notificationsStartIndex + index

    fun requestMainMenuFocus(mainMenuFocusRequester: FocusRequester?): Boolean {
        val requester = mainMenuFocusRequester ?: return false
        focusMoveJob?.cancel()
        focusMoveJob = scope.launch { requestFocusUntilTimeout(requester) }
        return true
    }

    fun recordNotificationFocus(
        index: Int,
        notificationIds: List<Int>,
    ) {
        if (index !in notificationIds.indices) return
        focusRestoreState.onItemFocused(notificationIds[index], index)
    }

    fun handleNotificationFocus(
        index: Int,
        notificationIds: List<Int>,
    ) {
        if (suppressNotificationFocusUpdates) return
        recordNotificationFocus(index, notificationIds)
    }

    suspend fun requestFocusAfterScroll(
        index: Int,
        notificationIds: List<Int>,
        focusRequester: FocusRequester,
        animateScroll: Boolean = false,
    ) {
        if (index !in notificationIds.indices) return
        recordNotificationFocus(index, notificationIds)
        val itemIndex = notificationItemIndex(index)
        if (animateScroll) {
            listState.animateScrollToItem(itemIndex)
        } else {
            listState.scrollToItem(itemIndex)
        }
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.any { it.index == itemIndex }
        }.first { it }
        requestFocusUntilTimeout(focusRequester)
    }

    /**
     * Пустой список не фокусируется (без подсветки фокус в нём невидим), поэтому «верх списка»
     * для пустого состояния — кнопка «Мои подписки».
     */
    suspend fun requestEmptyFocusAfterScroll(animateScroll: Boolean = false) {
        val targetIndex = mySubscriptionsItemIndex
        if (animateScroll) {
            listState.animateScrollToItem(0)
        } else {
            listState.scrollToItem(0)
        }
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }
        }.first { it }
        requestFocusUntilTimeout(focusRequesters.mySubscriptionsFocusRequester)
    }

    fun requestFocusAtIndex(
        index: Int,
        notificationIds: List<Int>,
        focusRequester: FocusRequester,
    ) {
        if (index !in notificationIds.indices) return
        focusMoveJob?.cancel()
        recordNotificationFocus(index, notificationIds)
        val itemIndex = notificationItemIndex(index)
        if (listState.layoutInfo.visibleItemsInfo.any { it.index == itemIndex } &&
            requestFocusSafely(focusRequester)
        ) {
            return
        }
        focusMoveJob = scope.launch {
            requestFocusAfterScroll(
                index = index,
                notificationIds = notificationIds,
                focusRequester = focusRequester,
                animateScroll = true,
            )
        }
    }

    fun requestNotificationFocus(
        index: Int,
        notificationIds: List<Int>,
    ): Boolean {
        if (index !in notificationIds.indices) return false
        handleNotificationFocus(index, notificationIds)
        requestFocusAtIndex(
            index = index,
            notificationIds = notificationIds,
            focusRequester = focusRequesters.rowFocusRequester(index, notificationIds[index]),
        )
        return true
    }

    fun requestPreviousNotificationFocus(
        index: Int,
        notificationIds: List<Int>,
        aboveListFocusRequester: FocusRequester,
        aboveListItemIndex: Int,
    ): Boolean {
        if (index > 0) {
            return requestNotificationFocus(index - 1, notificationIds)
        }
        if (requestFocusSafely(aboveListFocusRequester)) {
            return true
        }
        focusMoveJob?.cancel()
        focusMoveJob = scope.launch {
            listState.animateScrollToItem(aboveListItemIndex)
            snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.any { it.index == aboveListItemIndex }
            }.first { it }
            requestFocusUntilTimeout(aboveListFocusRequester)
        }
        return true
    }

    fun requestDeleteFocus(
        index: Int,
        notificationIds: List<Int>,
    ) {
        if (index !in notificationIds.indices) return
        handleNotificationFocus(index, notificationIds)
        requestFocusAtIndex(index, notificationIds, focusRequesters.deleteFocusRequester(notificationIds[index]))
    }

    fun requestEmptyOrTopFocus() {
        focusMoveJob?.cancel()
        focusMoveJob = scope.launch { requestEmptyFocusAfterScroll() }
    }

    /** Resumes the "open notification -> navigate -> come back" flow once we're active again. */
    fun beginRestoreAfterNotificationOpen(notificationIds: List<Int>) {
        val request = openNotificationRequest ?: return
        val targetIndex = notificationIds.indexOf(request.notificationId)
            .takeIf { it >= 0 }
            ?: focusRestoreState.targetIndex(notificationIds)
        if (targetIndex == null || targetIndex !in notificationIds.indices) {
            clearOpenNotificationRequest()
            return
        }
        suppressNotificationFocusUpdates = true
        recordNotificationFocus(targetIndex, notificationIds)
        val fallback = focusRequesters.rowFocusRequester(targetIndex, notificationIds[targetIndex])
        restoreFocusJob = launchTvLazyListKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = notificationIds,
            listState = listState,
            itemFocusRequesters = focusRequesters.rowFocusRequestersById(notificationIds),
            fallbackFocusRequester = fallback,
            fallbackIndex = targetIndex,
            lazyIndexOffset = notificationsStartIndex,
            onRestoreFinished = { clearOpenNotificationRequest() },
        )
    }
}

@Composable
internal fun rememberNotificationsTabState(listState: LazyListState): NotificationsTabState {
    val scope = rememberCoroutineScope()
    val focusRestoreState = rememberTvLazyFocusRestoreState<Int>("account_notifications")
    val pendingFocus = rememberNotificationsPendingFocus()
    return remember(listState) {
        NotificationsTabState(
            scope = scope,
            listState = listState,
            focusRestoreState = focusRestoreState,
            pendingFocus = pendingFocus,
        )
    }
}
