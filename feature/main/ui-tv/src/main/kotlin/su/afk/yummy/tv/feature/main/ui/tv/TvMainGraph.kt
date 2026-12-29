package su.afk.yummy.tv.feature.main.ui.tv

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.designsystem.components.rememberGlobalToastState
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogHost
import su.afk.yummy.tv.core.designsystem.dialog.ConfirmDialogHost
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.locals.LocalLibraryListStatuses
import su.afk.yummy.tv.core.designsystem.locals.LocalNowMillis
import su.afk.yummy.tv.core.designsystem.locals.LocalPosterCardSize
import su.afk.yummy.tv.core.designsystem.locals.LocalYaniMirrorActive
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalDecorationsEnabled
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalThemeOverride
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalPrompt
import su.afk.yummy.tv.core.designsystem.theme.YummyTvTheme
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.host.AppNavHost
import su.afk.yummy.tv.core.navigation.manager.BackStackHost
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.main.MainState
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.api.MainGraph
import su.afk.yummy.tv.feature.main.ui.tv.model.tvMenuItems
import su.afk.yummy.tv.feature.main.ui.tv.navigation.TvNavigationHolder
import su.afk.yummy.tv.feature.main.ui.tv.navigation.tvNavPopTransitionSpec
import su.afk.yummy.tv.feature.main.ui.tv.navigation.tvNavTransitionSpec
import su.afk.yummy.tv.feature.main.ui.tv.view.GuestAuthPromptTvDialog
import su.afk.yummy.tv.feature.main.ui.tv.view.GuestLibraryTransferTvDialog
import su.afk.yummy.tv.feature.main.ui.tv.view.TvMainScaffold
import su.afk.yummy.tv.feature.main.ui.tv.view.YaniAppTokenTvDialog
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class TvMainGraph(
    private val appClock: AppClock,
    private val navManager: INavigationManager,
    private val backStackHost: BackStackHost,
    private val navigationHolder: TvNavigationHolder,
) : MainGraph {

    fun resetForAccountChange() = navManager.resetAllRoots()

    @Composable
    override fun MainGraph() {
        val viewModel: MainViewModel = appViewModel()
        val inAppFlow = navManager.appBackStack.isNotEmpty()
        val atRoot = !inAppFlow && navManager.backStack.size <= 1
        val currentDestination = navManager.backStack.lastOrNull()
        val isRequiredUpdateDestination =
            currentDestination is UpdateDestination && currentDestination.required
        val showMainMenu = atRoot && !isRequiredUpdateDestination

        ScreenNavigator(viewModel) { state, effect, onEvent ->
            val toast = rememberGlobalToastState()
            effect.collectAsEffect { eff ->
                when (eff) {
                    is MainState.Effect.ShowToast -> toast.show(eff.message)
                }
            }

            YummyTvTheme(
                appTheme = state.appTheme,
                backgroundStyle = state.backgroundStyle,
                isTelevision = true,
            ) {
                CompositionLocalProvider(
                    LocalPosterCardSize provides state.posterCardSize,
                    LocalIsOffline provides !state.isOnline,
                    LocalYaniMirrorActive provides state.isYaniMirrorActive,
                    LocalSeasonalThemeOverride provides state.seasonalThemeOverride,
                    LocalSeasonalDecorationsEnabled provides state.seasonalDecorationsEnabled,
                    LocalNowMillis provides appClock::nowMillis,
                    LocalLibraryListStatuses provides state.libraryListStatuses,
                ) {
                    ConfirmDialogHost(isTelevision = true)
                    ChoiceDialogHost(isTelevision = true)
                    SeasonalPrompt(
                        theme = state.seasonalPrompt,
                        isTelevision = true,
                        ready = showMainMenu,
                        onAnswer = { disable -> onEvent(MainState.Event.SeasonalPromptAnswered(disable)) },
                    )
                    YaniAppTokenTvDialog(
                        visible = state.showYaniAppLimitDialog,
                        ready = showMainMenu && state.seasonalPrompt == null,
                        onDismiss = { onEvent(MainState.Event.YaniAppLimitDialogDismissed) },
                    )
                    GuestAuthPromptTvDialog(
                        visible = state.showGuestAuthPrompt,
                        ready = showMainMenu && state.seasonalPrompt == null && !state.showYaniAppLimitDialog,
                        onSignIn = { onEvent(MainState.Event.GuestAuthPromptSignInSelected) },
                        onDismiss = { onEvent(MainState.Event.GuestAuthPromptDismissed) },
                    )
                    GuestLibraryTransferTvDialog(
                        prompt = state.guestLibraryTransferPrompt,
                        ready = state.guestLibraryTransferPrompt?.isManualRequest == true ||
                            (showMainMenu && state.seasonalPrompt == null && !state.showYaniAppLimitDialog),
                        onConfirm = { onEvent(MainState.Event.GuestLibraryTransferConfirmed) },
                        onDismiss = { onEvent(MainState.Event.GuestLibraryTransferDismissed) },
                    )
                    TvMainScaffold(
                        selectedRoot = navManager.currentRoot,
                        contentFocusKey = navManager.currentRoot to currentDestination,
                        menuItems = tvMenuItems,
                        state = state,
                        showMainMenu = showMainMenu,
                        applyTopSafeDrawingInset = currentDestination !is PlayerDestination,
                        onEvent = onEvent,
                        toastMessage = toast.message,
                        showSeasonalOverlay = currentDestination !is PlayerDestination,
                    ) {
                        val popTransitionSpec = remember(state.navTransitionStyle) {
                            tvNavPopTransitionSpec(state.navTransitionStyle)
                        }
                        AppNavHost(
                            navManager = navManager,
                            backStackHost = backStackHost,
                            registrars = navigationHolder.registrars,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = remember(state.navTransitionStyle) {
                                tvNavTransitionSpec(state.navTransitionStyle)
                            },
                            popTransitionSpec = popTransitionSpec,
                            predictivePopTransitionSpec = remember(popTransitionSpec) {
                                { popTransitionSpec() }
                            },
                        )
                    }
                }
            }
        }
    }
}
