package su.afk.yummy.tv.feature.settings.desktop.navigator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentIndexerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.IDesktopSettingsEntry
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureKind
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class SettingsDesktopNavRegistrar : IDesktopSettingsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<SettingsDestination> {
                SettingsEntryBody(nav = nav)
            }
            entry<SettingsCategoryDestination> {
                SettingsEntryBody(nav = nav)
            }
            entry<SettingsHomeBlocksDestination> {
                StructureEntryBody(kind = SettingsStructureKind.HOME_BLOCKS, nav = nav)
            }
            entry<SettingsDetailsSectionsDestination> {
                StructureEntryBody(kind = SettingsStructureKind.DETAILS_SECTIONS, nav = nav)
            }
            entry<SettingsLibraryTabOrderDestination> {
                StructureEntryBody(kind = SettingsStructureKind.LIBRARY_TAB_ORDER, nav = nav)
            }
        }
}

@Composable
private fun StructureEntryBody(kind: SettingsStructureKind, nav: INavigationManager) {
    val settingsVm = appViewModel<SettingsViewModel>()
    val state by settingsVm.state.collectAsState()
    SettingsStructureDesktopScreen(
        kind = kind,
        state = state,
        onEvent = settingsVm::setEvent,
        onBack = nav::back,
    )
}

@Composable
private fun SettingsEntryBody(nav: INavigationManager) {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    val diagnostics = remember(koin) { koin.get<DesktopSettingsDiagnostics>() }
    val torrServerChecker = remember(koin) { koin.getOrNull<TorrServerChecker>() }
    val presenter = appViewModel<ClientSettingsViewModel>()
    val settingsVm = appViewModel<SettingsViewModel>()
    val settingsState by settingsVm.state.collectAsState()
    val state by presenter.state.collectAsState()
    val context = LocalPlatformContext.current
    SettingsDesktopScreen(
        settingsState = settingsState,
        onSettingsEvent = settingsVm::setEvent,
        probeTorrent = { draft, indexer ->
            probeWithChecker(torrServerChecker, draft, indexer)
        },
        saveLog = diagnostics::saveLog,
        cacheSize = {
            val loader = SingletonImageLoader.get(context)
            withContext(Dispatchers.IO) {
                val disk = loader.diskCache?.size ?: 0L
                val ram = loader.memoryCache?.size ?: 0L
                "RAM ${ram / 1024} KiB · SSD ${disk / 1024} KiB"
            }
        },
        shareDiagnostics = diagnostics::shareDiagnostics,
        clearCaches = {
            val loader = SingletonImageLoader.get(context)
            diagnostics.purgeStorageCaches()
            loader.memoryCache?.clear()
            withContext(Dispatchers.IO) { loader.diskCache?.clear() }
        },
        state = state,
        effect = presenter.effect,
        onEvent = presenter::onEvent,
        onHomeBlocks = { nav.navigate(SettingsHomeBlocksDestination) },
        onDetailsSections = { nav.navigate(SettingsDetailsSectionsDestination) },
        onLibraryTabOrder = { nav.navigate(SettingsLibraryTabOrderDestination) },
        onUpdate = { nav.navigate(UpdateDestination(version = "", apkUrl = "", changelog = "")) },
    )
}

private suspend fun probeWithChecker(
    checker: TorrServerChecker?,
    settings: TorrentSettings,
    indexer: TorrentIndexer?,
): TorrServerCheckResult {
    if (checker == null) return TorrServerCheckResult.Unreachable
    if (indexer == null) return checker.check(settings)
    return when (val result = checker.checkIndexer(settings, indexer)) {
        TorrentIndexerCheckResult.Ok -> TorrServerCheckResult.Ok("")
        TorrentIndexerCheckResult.Unauthorized -> TorrServerCheckResult.Unauthorized
        TorrentIndexerCheckResult.Unreachable -> TorrServerCheckResult.Unreachable
        is TorrentIndexerCheckResult.UnexpectedResponse -> TorrServerCheckResult.UnexpectedResponse(result.httpCode)
    }
}
