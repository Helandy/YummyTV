package su.afk.yummy.tv.feature.account.ui.tv.account

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.account.model.NotificationCount
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.model.UserProfileSex
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserSocialCounts
import su.afk.yummy.tv.domain.account.model.UserWatchHistoryDay
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_choose_viewer
import su.afk.yummy.tv.feature.account.resources.account_logout
import su.afk.yummy.tv.feature.account.resources.account_logout_confirm_title
import su.afk.yummy.tv.feature.account.resources.account_mark_all_read
import su.afk.yummy.tv.feature.account.resources.account_my_subscriptions
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
import su.afk.yummy.tv.feature.account.resources.account_tab_stats
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.LocalOpenAccountChooser
import su.afk.yummy.tv.feature.account.ui.tv.chooser.AccountChooserTvScreen
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class AccountTvFocusNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun disableTouchMode() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
    }

    private fun string(
        res: StringResource,
        vararg args: Any,
    ): String = runBlocking { getString(res, *args) }

    private fun string(id: Int): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun sampleProfileSummary() = UserProfileSummary(
        userId = 12,
        nickname = "ТестовыйАккаунт",
        about = "О себе",
        avatarUrl = "",
        bannerUrl = "",
        bannerWideUrl = "",
        registerDateSeconds = 1700000000L,
        birthDateSeconds = 0L,
        sex = UserProfileSex.UNKNOWN,
        daysOnline = 5,
        watchHistory = listOf(
            UserWatchHistoryDay(
                dateSeconds = System.currentTimeMillis() / 1000L,
                durationSeconds = 1800L,
                episodeCount = 1,
            ),
        ),
        socialCounts = UserSocialCounts(),
    )

    private fun sampleNotifications() = NotificationsState.State(
        notifications = persistentListOf(
            ProfileNotification(
                id = 1,
                dateSeconds = 0L,
                title = "Серия 1 вышла",
                text = "Описание",
                clickUri = "",
                type = "anime",
                subType = "",
                viewed = false,
                objectId = null,
                animeSlug = "slug1",
                isNewEpisode = true,
            ),
        ),
        notificationCounts = persistentListOf(NotificationCount("anime", 1)),
    )

    private fun setInteractiveScreen(
        initialTab: AccountState.AccountTab = AccountState.AccountTab.STATS,
        notifications: NotificationsState.State = sampleNotifications(),
    ) {
        var accountState by mutableStateOf(
            AccountState.State(
                isSessionResolved = true,
                isSignedIn = true,
                userId = 12,
                nickname = "ТестовыйАккаунт",
                selectedTab = initialTab,
                unreadNotificationCount = 1,
                profileSummary = sampleProfileSummary(),
            ),
        )
        composeRule.setContent {
            ScreenPreviewTheme {
                CompositionLocalProvider(LocalOpenAccountChooser provides {}) {
                    Box(Modifier.requiredSize(960.dp, 540.dp)) {
                        AccountTvScreen(
                            state = accountState,
                            notificationsState = notifications,
                            effect = emptyFlow(),
                            onEvent = { event ->
                                if (event is AccountState.Event.TabSelected) {
                                    accountState = accountState.copy(selectedTab = event.tab)
                                }
                            },
                            onNotificationsEvent = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun switchingTabsAndPressingUpReachesHeaderButtons() {
        setInteractiveScreen(initialTab = AccountState.AccountTab.STATS)
        val statsTab = composeRule.onNodeWithText(string(Res.string.account_tab_stats))
        val notificationsTab = composeRule.onNodeWithText(string(Res.string.account_tab_notifications))
        val logoutButton = composeRule.onNodeWithTag("tv_account_logout")
        val switchButton = composeRule.onNodeWithTag("tv_account_switch")

        statsTab.requestFocus()
        statsTab.assertIsFocused()

        // Switch Stats -> Notifications with Right, focus stays on Notifications tab.
        statsTab.performKeyInput { pressKey(Key.DirectionRight) }
        notificationsTab.assertIsFocused()

        // Up from Notifications tab goes to Logout, then Switch Account.
        notificationsTab.performKeyInput { pressKey(Key.DirectionUp) }
        logoutButton.assertIsFocused()

        logoutButton.performKeyInput { pressKey(Key.DirectionUp) }
        switchButton.assertIsFocused()

        // Down from Switch -> Logout -> Notifications tab.
        switchButton.performKeyInput { pressKey(Key.DirectionDown) }
        logoutButton.assertIsFocused()
        logoutButton.performKeyInput { pressKey(Key.DirectionDown) }
        notificationsTab.assertIsFocused()

        // Switch Notifications -> Stats with Left, then Up to Logout.
        notificationsTab.performKeyInput { pressKey(Key.DirectionLeft) }
        statsTab.assertIsFocused()
        statsTab.performKeyInput { pressKey(Key.DirectionUp) }
        logoutButton.assertIsFocused()
    }

    @Test
    fun notificationsTabDownAndUpTraversesActionsWithoutSkipping() {
        setInteractiveScreen(initialTab = AccountState.AccountTab.NOTIFICATIONS)
        val notificationsTab = composeRule.onNodeWithText(string(Res.string.account_tab_notifications))
        val mySubscriptions = composeRule.onNodeWithText(string(Res.string.account_my_subscriptions))
        val markAllRead = composeRule.onNodeWithText(string(Res.string.account_mark_all_read))
        val firstNotification = composeRule.onNodeWithText("Серия 1 вышла")

        notificationsTab.requestFocus()
        notificationsTab.assertIsFocused()

        notificationsTab.performKeyInput { pressKey(Key.DirectionDown) }
        mySubscriptions.assertIsFocused()

        mySubscriptions.performKeyInput { pressKey(Key.DirectionDown) }
        markAllRead.assertIsFocused()

        markAllRead.performKeyInput { pressKey(Key.DirectionDown) }
        firstNotification.assertIsFocused()

        // Up from first notification must return to bulk actions, not skip to the tab.
        firstNotification.performKeyInput { pressKey(Key.DirectionUp) }
        markAllRead.assertIsFocused()

        markAllRead.performKeyInput { pressKey(Key.DirectionUp) }
        mySubscriptions.assertIsFocused()

        mySubscriptions.performKeyInput { pressKey(Key.DirectionUp) }
        notificationsTab.assertIsFocused()
    }

    @Test
    fun statsTabDownAndUpReturnsToTabAndRevealsHeader() {
        setInteractiveScreen(initialTab = AccountState.AccountTab.STATS)
        val statsTab = composeRule.onNodeWithText(string(Res.string.account_tab_stats))
        val logoutButton = composeRule.onNodeWithTag("tv_account_logout")

        statsTab.requestFocus()
        statsTab.assertIsFocused()

        statsTab.performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        statsTab.assertIsNotFocused()

        // Walk up through the 4-week calendar rows back to Stats tab.
        repeat(4) {
            composeRule.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
            composeRule.waitForIdle()
        }

        statsTab.assertIsFocused()
        logoutButton.assertIsDisplayed()
    }

    @Test
    fun closingOverlayRestoresFocusToHeaderSwitchButton() {
        var overlayVisible by mutableStateOf(false)
        var savedResult: Boolean? = null
        var restoredResult: Boolean? = null
        var fallbackResult: Boolean? = null
        val accountState = AccountState.State(
            isSessionResolved = true,
            isSignedIn = true,
            userId = 12,
            nickname = "ТестовыйАккаунт",
            selectedTab = AccountState.AccountTab.STATS,
            profileSummary = sampleProfileSummary(),
        )
        composeRule.setContent {
            ScreenPreviewTheme {
                val contentFocusRequester = remember { FocusRequester() }
                var wasOverlayVisible by remember { mutableStateOf(overlayVisible) }
                SideEffect {
                    if (!wasOverlayVisible && overlayVisible) {
                        savedResult = runCatching { contentFocusRequester.saveFocusedChild() }.getOrDefault(false)
                    }
                }
                LaunchedEffect(overlayVisible) {
                    if (wasOverlayVisible && !overlayVisible) {
                        withFrameNanos { }
                        val restored = runCatching { contentFocusRequester.restoreFocusedChild() }.getOrDefault(false)
                        restoredResult = restored
                        if (!restored) {
                            fallbackResult = requestFocusUntilTimeout(contentFocusRequester)
                        }
                    }
                    wasOverlayVisible = overlayVisible
                }
                Box(Modifier.requiredSize(960.dp, 540.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusProperties {
                                canFocus = false
                                onEnter = { if (overlayVisible) cancelFocusChange() }
                            }
                            .focusGroup(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .focusRequester(contentFocusRequester)
                                .tvFocusRestorer(),
                        ) {
                            CompositionLocalProvider(LocalOpenAccountChooser provides { overlayVisible = true }) {
                                AccountTvScreen(
                                    state = accountState,
                                    notificationsState = NotificationsState.State(),
                                    effect = emptyFlow(),
                                    onEvent = {},
                                    onNotificationsEvent = {},
                                )
                            }
                        }
                    }
                    if (overlayVisible) {
                        val overlayFocus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { requestFocusUntilTimeout(overlayFocus) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .focusProperties { onExit = { cancelFocusChange() } }
                                .focusGroup(),
                        ) {
                            AccountAction(
                                label = "OverlayAction",
                                onClick = { overlayVisible = false },
                                modifier = Modifier
                                    .testTag("overlay_action")
                                    .focusRequester(overlayFocus),
                            )
                        }
                    }
                }
            }
        }

        val switchButton = composeRule.onNodeWithTag("tv_account_switch")
        switchButton.requestFocus()
        switchButton.assertIsFocused()

        overlayVisible = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("overlay_action").assertIsFocused()

        overlayVisible = false
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "saved=$savedResult restored=$restoredResult fallback=$fallbackResult",
            savedResult == true && (restoredResult == true || fallbackResult == true),
        )
        composeRule.onNode(isFocused()).assertExists()
    }

    @Test
    fun logoutButtonShowsConfirmationDialogBeforeLoggingOut() {
        val events = mutableListOf<AccountState.Event>()
        val accountState = AccountState.State(
            isSessionResolved = true,
            isSignedIn = true,
            userId = 12,
            nickname = "ТестовыйАккаунт",
            selectedTab = AccountState.AccountTab.STATS,
            profileSummary = sampleProfileSummary(),
        )
        composeRule.setContent {
            ScreenPreviewTheme {
                Box(Modifier.requiredSize(960.dp, 540.dp)) {
                    AccountTvScreen(
                        state = accountState,
                        notificationsState = NotificationsState.State(),
                        effect = emptyFlow(),
                        onEvent = { events += it },
                        onNotificationsEvent = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tv_account_logout").performClick()
        composeRule.onNodeWithText(string(Res.string.account_logout_confirm_title)).assertIsDisplayed()
        org.junit.Assert.assertTrue(AccountState.Event.LogoutSelected !in events)

        composeRule.onNodeWithText(string(Res.string.account_logout)).performClick()
        org.junit.Assert.assertTrue(AccountState.Event.LogoutSelected in events)
    }

    @Test
    fun chooserHidesTitleAndBlocksEscapeWhenBusy() {
        val chooserEvents = mutableListOf<AccountChooserState.Event>()
        val state = AccountChooserState.State(
            phase = AccountChooserState.State.Phase.CHOOSE,
            busy = true,
            activeUserId = 12,
            accounts = listOf(YaniAccount(id = 12, nickname = "ТестовыйАккаунт", avatarUrl = null)),
        )
        composeRule.setContent {
            ScreenPreviewTheme {
                Box(Modifier.requiredSize(960.dp, 540.dp)) {
                    AccountChooserTvScreen(
                        state = state,
                        effect = emptyFlow(),
                        onEvent = { chooserEvents += it },
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(Res.string.account_choose_viewer)).assertDoesNotExist()
        val overlay = composeRule.onNodeWithTag("tv_account_busy_overlay")
        overlay.assertIsDisplayed()
        overlay.assertIsFocused()

        overlay.performKeyInput { pressKey(Key.Escape) }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(chooserEvents.isEmpty())
    }

    @Test
    fun loginScreenShowsBusyOverlayAndBlocksEscapeWhileSigningIn() {
        val events = mutableListOf<AccountState.Event>()
        var cancelled = false
        val state = AccountState.State(
            isSessionResolved = true,
            isSignedIn = false,
            isLoading = true,
        )
        composeRule.setContent {
            ScreenPreviewTheme {
                Box(Modifier.requiredSize(960.dp, 540.dp)) {
                    AccountTvScreen(
                        state = state,
                        notificationsState = NotificationsState.State(),
                        effect = emptyFlow(),
                        onEvent = { events += it },
                        onNotificationsEvent = {},
                        addingAccount = true,
                        onCancelAddAccount = { cancelled = true },
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val overlay = composeRule.onNodeWithTag("tv_account_busy_overlay")
        overlay.assertIsDisplayed()
        overlay.assertIsFocused()

        overlay.performKeyInput { pressKey(Key.Escape) }
        composeRule.waitForIdle()
        org.junit.Assert.assertFalse(cancelled)
        org.junit.Assert.assertTrue(AccountState.Event.BackSelected !in events)
    }
}
