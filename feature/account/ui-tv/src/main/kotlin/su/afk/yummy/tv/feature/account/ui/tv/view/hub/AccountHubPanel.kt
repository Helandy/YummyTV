@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.view.hub

import android.widget.Toast
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.TvCenteredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvGridHeaderBringIntoView
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.model.AccountUiError
import su.afk.yummy.tv.feature.account.ui.tv.account.model.rememberNotificationsTabState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.ui.tv.utils.accountErrorMessage
import su.afk.yummy.tv.feature.account.ui.tv.view.notifications.NotificationsTabEffects
import su.afk.yummy.tv.feature.account.ui.tv.view.notifications.NotificationsTabOverlays
import su.afk.yummy.tv.feature.account.ui.tv.view.notifications.notificationsTabItems
import su.afk.yummy.tv.feature.account.ui.tv.view.stats.statsTabItems

@Composable
internal fun AccountHubPanel(
    state: AccountState.State,
    notificationsState: NotificationsState.State,
    onEvent: (AccountState.Event) -> Unit,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
    initialFocusRequester: FocusRequester? = null,
    isActiveDestination: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val notificationsTabState = rememberNotificationsTabState(listState = listState)

    val headerFocusRequester = remember { FocusRequester() }
    val statsTabFocusRequester = remember { FocusRequester() }
    val notificationsTabFocusRequester = remember { FocusRequester() }
    val errorRetryFocusRequester = remember { FocusRequester() }
    val profileOverviewFocusRequester = remember { FocusRequester() }

    val selectedTabFocusRequester = when (state.selectedTab) {
        AccountState.AccountTab.STATS -> statsTabFocusRequester
        AccountState.AccountTab.NOTIFICATIONS -> notificationsTabFocusRequester
    }

    val notificationIds = remember(notificationsState.notifications) {
        notificationsState.notifications.map { it.id }
    }
    val notificationReadStates = remember(notificationsState.notifications) {
        notificationsState.notifications.map { it.viewed }
    }
    val unreadCount = notificationsState.unreadNotificationCount
    val onMarkAllRead: (() -> Unit)? = if (unreadCount > 0) {
        { onNotificationsEvent(NotificationsState.Event.AllNotificationsReadSelected) }
    } else {
        null
    }
    val showOpeningOverlay =
        state.selectedTab == AccountState.AccountTab.NOTIFICATIONS &&
            (notificationsState.isNotificationOpening || notificationsTabState.showOpeningOverlayImmediately)

    val hubErrorMessage = when (state.selectedTab) {
        AccountState.AccountTab.STATS -> (
            state.error ?: state.hubError.takeIf { it != AccountUiError.OPEN_NOTIFICATION_FAILED }
            ).accountErrorMessage()

        AccountState.AccountTab.NOTIFICATIONS -> (
            state.error ?: notificationsState.error.takeIf { it != AccountUiError.OPEN_NOTIFICATION_FAILED }
            ).accountErrorMessage()
    }
    val hasHubError = hubErrorMessage != null
    val hasCountsOrNotifications =
        notificationsState.notificationCounts.any { it.count > 0 } ||
            notificationsState.notifications.isNotEmpty()
    val mySubscriptionsItemIndex = BASE_CONTENT_ITEM_INDEX + if (hasHubError) 1 else 0
    val notificationsStartIndex = mySubscriptionsItemIndex + 1 + if (hasCountsOrNotifications) 1 else 0

    SideEffect {
        notificationsTabState.mySubscriptionsItemIndex = mySubscriptionsItemIndex
        notificationsTabState.notificationsStartIndex = notificationsStartIndex
    }

    val context = LocalContext.current
    val openNotificationFailed = AccountUiError.OPEN_NOTIFICATION_FAILED.accountErrorMessage()
    LaunchedEffect(notificationsState.error) {
        if (notificationsState.error == AccountUiError.OPEN_NOTIFICATION_FAILED && openNotificationFailed != null) {
            Toast.makeText(context, openNotificationFailed, Toast.LENGTH_SHORT).show()
        }
    }

    if (state.selectedTab == AccountState.AccountTab.NOTIFICATIONS) {
        NotificationsTabEffects(
            notificationsTabState = notificationsTabState,
            notificationIds = notificationIds,
            notificationReadStates = notificationReadStates,
            isActiveDestination = isActiveDestination,
            isNotificationsLoading = notificationsState.isNotificationsLoading,
            isNotificationOpening = notificationsState.isNotificationOpening,
            showOpeningOverlay = showOpeningOverlay,
            hubError = notificationsState.error,
        )
    }

    fun focusHeader(): Boolean {
        if (runCatching { headerFocusRequester.requestFocus() }.isSuccess) return true
        scope.launch {
            listState.animateScrollToItem(HEADER_ITEM_INDEX)
            requestFocusUntilTimeout(headerFocusRequester)
        }
        return true
    }

    fun focusSelectedTab(): Boolean {
        if (runCatching { selectedTabFocusRequester.requestFocus() }.isSuccess) return true
        scope.launch {
            listState.animateScrollToItem(HEADER_ITEM_INDEX)
            requestFocusUntilTimeout(selectedTabFocusRequester)
        }
        return true
    }

    val tabContentFocusRequester: FocusRequester? = when {
        hasHubError -> errorRetryFocusRequester
        state.selectedTab == AccountState.AccountTab.STATS ->
            profileOverviewFocusRequester.takeIf { state.profileSummary != null }

        else -> notificationsTabState.focusRequesters.mySubscriptionsFocusRequester
    }

    val topExitFocusRequester = if (hasHubError) errorRetryFocusRequester else selectedTabFocusRequester
    fun focusTopFromContent(): Boolean {
        if (hasHubError && runCatching { errorRetryFocusRequester.requestFocus() }.isSuccess) {
            return true
        }
        return focusSelectedTab()
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.96f)
            .widthIn(max = 1680.dp),
    ) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides TvCenteredGridBringIntoViewSpec) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "account_header") {
                    AccountHeader(
                        state = state,
                        onEvent = onEvent,
                        downFocusRequester = selectedTabFocusRequester,
                        logoutFocusRequester = headerFocusRequester,
                        modifier = Modifier.tvGridHeaderBringIntoView(),
                    )
                }
                item(key = "account_tabs") {
                    AccountTabs(
                        selected = state.selectedTab,
                        onSelected = { onEvent(AccountState.Event.TabSelected(it)) },
                        statsFocusRequester = statsTabFocusRequester,
                        notificationsFocusRequester = notificationsTabFocusRequester,
                        selectedTabAliasFocusRequester = initialFocusRequester,
                        unreadCount = state.unreadNotificationCount,
                        upFocusRequester = headerFocusRequester,
                        onDirectionUp = ::focusHeader,
                        contentFocusRequester = tabContentFocusRequester,
                        onContentRequested = {
                            tabContentFocusRequester?.let { runCatching { it.requestFocus() }.isSuccess } ?: false
                        },
                        modifier = Modifier.tvGridHeaderBringIntoView(),
                    )
                }
                if (hubErrorMessage != null) {
                    item(key = "account_hub_error") {
                        val belowErrorRequester = when (state.selectedTab) {
                            AccountState.AccountTab.STATS ->
                                profileOverviewFocusRequester.takeIf { state.profileSummary != null }

                            AccountState.AccountTab.NOTIFICATIONS ->
                                notificationsTabState.focusRequesters.mySubscriptionsFocusRequester
                        }
                        AccountHubError(
                            error = hubErrorMessage,
                            onRetry = {
                                onEvent(AccountState.Event.RefreshHubSelected)
                                if (state.selectedTab == AccountState.AccountTab.NOTIFICATIONS) {
                                    onNotificationsEvent(NotificationsState.Event.RefreshSelected)
                                }
                            },
                            retryFocusRequester = errorRetryFocusRequester,
                            modifier = Modifier
                                .tvWholeItemBringIntoView()
                                .focusProperties {
                                    up = selectedTabFocusRequester
                                    mainMenuFocusRequester?.let { left = it }
                                    belowErrorRequester?.let { down = it }
                                }
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (event.key) {
                                        Key.DirectionUp -> focusSelectedTab()
                                        Key.DirectionLeft -> {
                                            val requester = mainMenuFocusRequester ?: return@onPreviewKeyEvent false
                                            scope.launch { requestFocusUntilTimeout(requester) }
                                            true
                                        }

                                        else -> false
                                    }
                                },
                        )
                    }
                }
                when (state.selectedTab) {
                    AccountState.AccountTab.STATS -> statsTabItems(
                        state = state,
                        profileOverviewFocusRequester = profileOverviewFocusRequester,
                        topExitFocusRequester = topExitFocusRequester,
                        onTopExit = ::focusTopFromContent,
                    )

                    AccountState.AccountTab.NOTIFICATIONS -> notificationsTabItems(
                        notificationsState = notificationsState,
                        notificationsTabState = notificationsTabState,
                        notificationIds = notificationIds,
                        mainMenuFocusRequester = mainMenuFocusRequester,
                        topExitFocusRequester = topExitFocusRequester,
                        onTopExit = ::focusTopFromContent,
                        onMarkAllRead = onMarkAllRead,
                        markAllReadEnabled = !notificationsState.isNotificationsLoading,
                        onNotificationsEvent = onNotificationsEvent,
                    )
                }
            }
        }

        if (state.selectedTab == AccountState.AccountTab.NOTIFICATIONS) {
            NotificationsTabOverlays(
                notificationsTabState = notificationsTabState,
                showOpeningOverlay = showOpeningOverlay,
                onMarkAllRead = onMarkAllRead,
                onNotificationsEvent = onNotificationsEvent,
            )
        }
    }
}

private const val HEADER_ITEM_INDEX = 0
private const val BASE_CONTENT_ITEM_INDEX = 2
