package su.afk.yummy.tv.feature.main.ui.mobile

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.designsystem.components.rememberGlobalToastState
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogHost
import su.afk.yummy.tv.core.designsystem.dialog.ConfirmDialogHost
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.locals.LocalLibraryListStatuses
import su.afk.yummy.tv.core.designsystem.locals.LocalLibraryUserRatings
import su.afk.yummy.tv.core.designsystem.locals.LocalNowMillis
import su.afk.yummy.tv.core.designsystem.locals.LocalPosterCardSize
import su.afk.yummy.tv.core.designsystem.locals.LocalYaniMirrorActive
import su.afk.yummy.tv.core.designsystem.mobile.bar.LocalMobileBottomBarUpFocusRequester
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.onboarding.LocalOnboardingController
import su.afk.yummy.tv.core.designsystem.onboarding.OnboardingSpotlightOverlay
import su.afk.yummy.tv.core.designsystem.onboarding.OnboardingTourEffect
import su.afk.yummy.tv.core.designsystem.onboarding.rememberOnboardingController
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalDecorationsEnabled
import su.afk.yummy.tv.core.designsystem.seasonal.LocalSeasonalThemeOverride
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalPrompt
import su.afk.yummy.tv.core.designsystem.theme.YummyTvTheme
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.host.AppNavHost
import su.afk.yummy.tv.core.navigation.manager.BackStackHost
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.navigation.scene.FullscreenDestination
import su.afk.yummy.tv.feature.main.MainState
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.api.MainGraph
import su.afk.yummy.tv.feature.main.ui.mobile.model.mobileMenuItems
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileNavigationHolder
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.mobileNavPopTransitionSpec
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.mobileNavPredictivePopTransitionSpec
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.mobileNavTransitionSpec
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.rememberMobileListDetailSceneStrategy
import su.afk.yummy.tv.feature.main.ui.mobile.utils.mobileMainTourSteps
import su.afk.yummy.tv.feature.main.ui.mobile.view.GuestAuthPromptMobileDialog
import su.afk.yummy.tv.feature.main.ui.mobile.view.GuestLibraryTransferMobileDialog
import su.afk.yummy.tv.feature.main.ui.mobile.view.MobileMainScaffold
import su.afk.yummy.tv.feature.main.ui.mobile.view.YaniAppTokenMobileDialog
import su.afk.yummy.tv.feature.main.utils.MAIN_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class MobileMainGraph internal constructor(
    private val appClock: AppClock,
    private val navManager: INavigationManager,
    private val backStackHost: BackStackHost,
    private val navigationHolder: MobileNavigationHolder,
) : MainGraph {

    fun resetForAccountChange() = navManager.resetAllRoots()

    @Composable
    override fun MainGraph() = MainGraph(overlay = {})

    @Composable
    fun MainGraph(overlay: @Composable () -> Unit) {
        val viewModel: MainViewModel = appViewModel()
        val currentDestination = navManager.backStack.lastOrNull()
        val atTabRoot = navManager.appBackStack.isEmpty() && navManager.backStack.size <= 1
        val isRequiredUpdateDestination =
            currentDestination is UpdateDestination && currentDestination.required
        // Полноэкранные экраны (плеер, первичная настройка) не должны соседствовать с меню: бар
        // иначе держится только на atTabRoot, а тот зависит от того, успел ли таб-стек
        // проинициализироваться к моменту навигации из MainViewModel.init.
        val isFullscreenDestination = currentDestination is FullscreenDestination
        // Рейка на широком окне остаётся рядом с деталями, уходит только в полноэкранных сценах.
        val showRail = !isRequiredUpdateDestination && !isFullscreenDestination

        ScreenNavigator(viewModel) { state, effect, onEvent ->
            val accountSettingsFocusRequester = remember { FocusRequester() }
            val toast = rememberGlobalToastState()
            effect.collectAsEffect { eff ->
                when (eff) {
                    is MainState.Effect.ShowToast -> toast.show(eff.message)
                }
            }

            YummyTvTheme(
                appTheme = state.appTheme,
                backgroundStyle = state.backgroundStyle,
                isTelevision = false,
            ) {
                val onboarding = rememberOnboardingController()
                val tabRootReady = atTabRoot && !isRequiredUpdateDestination && !isFullscreenDestination
                CompositionLocalProvider(
                    LocalPosterCardSize provides state.posterCardSize,
                    LocalIsOffline provides !state.isOnline,
                    LocalYaniMirrorActive provides state.isYaniMirrorActive,
                    LocalSeasonalThemeOverride provides state.seasonalThemeOverride,
                    LocalSeasonalDecorationsEnabled provides state.seasonalDecorationsEnabled,
                    LocalNowMillis provides appClock::nowMillis,
                    LocalLibraryListStatuses provides state.libraryListStatuses,
                    LocalLibraryUserRatings provides state.libraryUserRatings,
                    LocalMobileBottomBarUpFocusRequester provides accountSettingsFocusRequester.takeIf {
                        atTabRoot && navManager.currentRoot == RootTab.ACCOUNT
                    },
                    LocalOnboardingController provides onboarding,
                ) {
                    ConfirmDialogHost(isTelevision = false)
                    ChoiceDialogHost(isTelevision = false)
                    SeasonalPrompt(
                        theme = state.seasonalPrompt,
                        isTelevision = false,
                        ready = tabRootReady,
                        onAnswer = { disable -> onEvent(MainState.Event.SeasonalPromptAnswered(disable)) },
                    )
                    YaniAppTokenMobileDialog(
                        visible = state.showYaniAppLimitDialog,
                        ready = tabRootReady && state.seasonalPrompt == null && !state.showMainOnboardingTour,
                        onDismiss = { onEvent(MainState.Event.YaniAppLimitDialogDismissed) },
                    )
                    GuestAuthPromptMobileDialog(
                        visible = state.showGuestAuthPrompt,
                        ready =
                        tabRootReady && state.seasonalPrompt == null && !state.showMainOnboardingTour &&
                            !state.showYaniAppLimitDialog,
                        onSignIn = { onEvent(MainState.Event.GuestAuthPromptSignInSelected) },
                        onDismiss = { onEvent(MainState.Event.GuestAuthPromptDismissed) },
                    )
                    GuestLibraryTransferMobileDialog(
                        prompt = state.guestLibraryTransferPrompt,
                        ready = state.guestLibraryTransferPrompt?.isManualRequest == true ||
                            (
                                tabRootReady &&
                                    state.seasonalPrompt == null &&
                                    !state.showMainOnboardingTour &&
                                    !state.showYaniAppLimitDialog
                                ),
                        onConfirm = { onEvent(MainState.Event.GuestLibraryTransferConfirmed) },
                        onDismiss = { onEvent(MainState.Event.GuestLibraryTransferDismissed) },
                    )
                    OnboardingTourEffect(
                        tourId = MAIN_ONBOARDING_TOUR_ID,
                        steps = mobileMainTourSteps,
                        show = state.showMainOnboardingTour && tabRootReady,
                        onFinished = { onEvent(MainState.Event.OnboardingMainTourFinished) },
                    )
                    MobileMainScaffold(
                        selectedDestination = navManager.currentRoot,
                        navigationBarStyle = state.mobileNavigationBarStyle,
                        menuItems = mobileMenuItems(
                            state.unreadNotificationsCount,
                            if (state.isYaniSignedIn) state.yaniAvatarUrl else "",
                        ),
                        showBottomBar = atTabRoot && !isRequiredUpdateDestination &&
                            !isFullscreenDestination,
                        showRail = showRail,
                        onDestinationSelected = { root ->
                            onEvent(MainState.Event.RootSelected(root, popToRootOnReselect = true))
                        },
                        toastMessage = toast.message,
                        // Как на ТВ: снег везде, кроме плеера (детали тоже украшены).
                        showSeasonalOverlay = currentDestination !is PlayerDestination,
                    ) {
                        AppNavHost(
                            navManager = navManager,
                            backStackHost = backStackHost,
                            registrars = navigationHolder.registrars,
                            modifier = Modifier.fillMaxSize(),
                            extraSceneStrategies = listOf(
                                rememberMobileListDetailSceneStrategy(currentDestination),
                            ),
                            transitionSpec = remember(state.navTransitionStyle) {
                                mobileNavTransitionSpec(state.navTransitionStyle)
                            },
                            popTransitionSpec = remember(state.navTransitionStyle) {
                                mobileNavPopTransitionSpec(state.navTransitionStyle)
                            },
                            predictivePopTransitionSpec = remember(state.navTransitionStyle) {
                                mobileNavPredictivePopTransitionSpec(state.navTransitionStyle)
                            },
                        )
                    }
                }
                // Поверх всего окна, включая нижний бар: вырез подсвечивает вкладки.
                OnboardingSpotlightOverlay(controller = onboarding)
                overlay()
            }
        }
    }
}
