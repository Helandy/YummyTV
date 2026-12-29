package su.afk.yummy.tv.feature.main.ui.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.util.prefs.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.Koin
import su.afk.yummy.tv.core.designsystem.desktop.DesktopScaffold
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.navigation.host.AppNavHost
import su.afk.yummy.tv.core.navigation.manager.BackStackHost
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.navigation.scene.DialogWindowSceneStrategy
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.main.MainState
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import su.afk.yummy.tv.feature.main.ui.desktop.model.Section
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.DesktopExternalLink
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.DesktopNavigationHolder
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.parseDesktopLink
import su.afk.yummy.tv.feature.main.ui.desktop.view.DesktopChoiceDialogHost
import su.afk.yummy.tv.feature.main.ui.desktop.view.DesktopGuide
import su.afk.yummy.tv.feature.main.ui.desktop.view.GuestLibraryTransferDesktopDialog
import su.afk.yummy.tv.feature.main.ui.desktop.view.YaniAppTokenDesktopDialog
import su.afk.yummy.tv.feature.main.ui.desktop.view.Sidebar
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.settings.ClientSettingsEvent
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.videodownload.handler.DesktopDownloadHandler

@Composable
fun DesktopScreen(
    koin: Koin,
    links: Flow<String> = emptyFlow(),
    notifyEpisode: (String) -> Unit = {},
    onFullscreenChanged: (Boolean) -> Unit = {},
) {
    val windowStore = remember { ViewModelStore() }
    DisposableEffect(windowStore) {
        onDispose { windowStore.clear() }
    }
    // ClientSettingsViewModel инициализирует ClientSettingsRepository до подписки MainViewModel на тот же DataStore.
    val clientSettingsVm = remember(windowStore, koin) {
        val factory = viewModelFactory { initializer { koin.get<ClientSettingsViewModel>() } }
        ViewModelProvider.create(windowStore, factory)[ClientSettingsViewModel::class]
    }
    val mainVm = remember(windowStore, koin) {
        val factory = viewModelFactory { initializer { koin.get<MainViewModel>() } }
        ViewModelProvider.create(windowStore, factory)[MainViewModel::class]
    }
    // Инициализирует наблюдение очереди для автоэкспорта завершённых загрузок на время работы окна.
    remember(koin) { koin.get<DesktopDownloadHandler>() }

    val navManager = remember(koin) { koin.get<INavigationManager>() }
    val backStackHost = remember(koin) { koin.get<BackStackHost>() }
    val navigationHolder = remember(koin) { koin.get<DesktopNavigationHolder>() }
    val engine = remember(koin) { koin.get<PlaybackEngine>() }
    val account = remember(koin) { koin.get<YaniAccountSettingsStore>() }
    val log = remember(koin) { koin.get<DesktopSectionLog>() }

    val prefs = remember { Preferences.userRoot().node("su/afk/yummy/desktop") }
    var sidebarExpandedPref by remember { mutableStateOf(prefs.get("expanded", null)?.toBooleanStrictOrNull()) }

    val clientSettingsState by clientSettingsVm.state.collectAsState()
    val options = clientSettingsState.draft
    val mainState by mainVm.state.collectAsState()
    val seasonal = mainState.seasonalDecorationsEnabled
    val recording = mainState.appLogRecordingEnabled
    val owner by account.yaniUserId.collectAsState(-1)
    val alerts = remember(owner) { SnackbarHostState() }

    LaunchedEffect(mainVm, alerts) {
        mainVm.effect.collect { eff ->
            when (eff) {
                is MainState.Effect.ShowToast -> alerts.showSnackbar(eff.message)
            }
        }
    }

    LaunchedEffect(owner) {
        if (owner >= 0) {
            koin.get<DesktopEpisodeNoticeHandler>().notices(owner).collect {
                runCatching { notifyEpisode(it) }
                alerts.showSnackbar(it)
            }
        }
    }

    LaunchedEffect(links) {
        links.collectLatest { input ->
            when (val target = parseDesktopLink(input)) {
                is DesktopExternalLink.Title -> navManager.navigate(DetailsSiteLinkDestination(target.slug))
                is DesktopExternalLink.Continue -> navManager.navigate(ContinueWatchingLaunchDestination(animeId = target.id))
                null -> Unit
            }
        }
    }

    val currentDestination = navManager.backStack.lastOrNull()
    val activeSection = if (currentDestination is PlayerDestination) {
        Section.Player
    } else {
        Section.fromRootTab(navManager.currentRoot)
    }
    val playbackState by engine.state.collectAsState()
    val isPlayerFullscreen = activeSection == Section.Player && playbackState.fullscreen

    LaunchedEffect(isPlayerFullscreen) {
        onFullscreenChanged(isPlayerFullscreen)
    }

    LaunchedEffect(activeSection, recording) {
        if (recording) log.record(activeSection.name) else log.clear()
    }

    CompositionLocalProvider(LocalAppKoin provides koin) {
        DesktopScaffold(
            appTheme = options.palette,
            backgroundStyle = options.backgroundStyle(),
            fullscreen = isPlayerFullscreen,
            modifier = Modifier
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (isPlayerFullscreen && event.key == Key.Escape) {
                        engine.toggleFullscreen()
                        return@onPreviewKeyEvent true
                    }
                    val primaryModifier = event.isCtrlPressed || event.isMetaPressed
                    if (!isPlayerFullscreen && primaryModifier && event.key == Key.F) {
                        navManager.switchRoot(RootTab.CATALOG)
                        return@onPreviewKeyEvent true
                    }
                    val playback = engine.state.value
                    if (activeSection != Section.Player || !playback.ready) return@onPreviewKeyEvent false
                    val allowBareKeys = isPlayerFullscreen
                    when {
                        event.key == Key.F11 -> engine.toggleFullscreen()
                        (allowBareKeys || primaryModifier) && event.key == Key.F -> engine.toggleFullscreen()
                        (allowBareKeys || primaryModifier) && event.key == Key.Spacebar -> engine.togglePause()
                        (allowBareKeys || primaryModifier) && event.key == Key.DirectionLeft -> engine.seek(playback.positionSeconds - 10)
                        (allowBareKeys || primaryModifier) && event.key == Key.DirectionRight -> engine.seek(playback.positionSeconds + 10)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }
                .onKeyEvent { event ->
                    val topDestination = navManager.appBackStack.lastOrNull() ?: navManager.backStack.lastOrNull()
                    val isRequiredUpdate = topDestination is UpdateDestination && topDestination.required
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Escape &&
                        !isRequiredUpdate &&
                        (navManager.appBackStack.isNotEmpty() || navManager.backStack.size > 1)
                    ) {
                        navManager.back()
                        true
                    } else {
                        false
                    }
                },
            navigation = { _ ->
                val expanded = sidebarExpandedPref ?: false
                Sidebar(
                    themeOverride = mainState.seasonalThemeOverride,
                    seasonal = seasonal,
                    section = activeSection,
                    expanded = expanded,
                    theme = options.theme,
                    select = { target ->
                        while (navManager.appBackStack.isNotEmpty()) {
                            navManager.back()
                        }
                        navManager.switchRoot(target.rootTab, reselectPopToRoot = true)
                    },
                    toggle = {
                        val next = !expanded
                        sidebarExpandedPref = next
                        prefs.putBoolean("expanded", next)
                    },
                    changeTheme = { theme ->
                        clientSettingsVm.onEvent(ClientSettingsEvent.ThemeChanged(theme))
                        clientSettingsVm.onEvent(ClientSettingsEvent.SaveClicked)
                    },
                )
            },
        ) { wide ->
            DesktopChoiceDialogHost()
            YaniAppTokenDesktopDialog(
                visible = mainState.showYaniAppLimitDialog,
                ready = activeSection != Section.Player,
                onDismiss = { mainVm.setEvent(MainState.Event.YaniAppLimitDialogDismissed) },
            )
            GuestLibraryTransferDesktopDialog(
                prompt = mainState.guestLibraryTransferPrompt,
                ready = mainState.guestLibraryTransferPrompt?.isManualRequest == true ||
                    (activeSection != Section.Player && !mainState.showYaniAppLimitDialog),
                onConfirm = { mainVm.setEvent(MainState.Event.GuestLibraryTransferConfirmed) },
                onDismiss = { mainVm.setEvent(MainState.Event.GuestLibraryTransferDismissed) },
            )
            SnackbarHost(alerts, Modifier.align(Alignment.BottomCenter).zIndex(1f))
            val homeOnTop = navManager.currentRoot == RootTab.HOME &&
                navManager.backStack.size <= 1 &&
                navManager.appBackStack.isEmpty()
            if (activeSection != Section.Player && homeOnTop) {
                DesktopGuide(
                    showSeasonalOffer = mainState.seasonalPrompt != null,
                    onEvent = mainVm::setEvent,
                    modifier = Modifier.align(Alignment.BottomEnd).zIndex(2f),
                )
            }
            CompositionLocalProvider(
                LocalDesktopCardSize provides options.cardSize,
                LocalDesktopWideWindow provides wide,
            ) {
                AppNavHost(
                    navManager = navManager,
                    backStackHost = backStackHost,
                    registrars = navigationHolder.registrars,
                    extraSceneStrategies = remember { listOf(DialogWindowSceneStrategy()) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
