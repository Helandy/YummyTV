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
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel
import su.afk.yummy.tv.feature.settings.IDesktopSettingsEntry
import su.afk.yummy.tv.feature.settings.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureKind
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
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
                SettingsStructureDesktopScreen(
                    kind = SettingsStructureKind.HOME_BLOCKS,
                    settings = appViewModel<DesktopPreferencesViewModel>(),
                    onBack = nav::back,
                )
            }
            entry<SettingsDetailsSectionsDestination> {
                SettingsStructureDesktopScreen(
                    kind = SettingsStructureKind.DETAILS_SECTIONS,
                    settings = appViewModel<DesktopPreferencesViewModel>(),
                    onBack = nav::back,
                )
            }
            entry<SettingsLibraryTabOrderDestination> {
                SettingsStructureDesktopScreen(
                    kind = SettingsStructureKind.LIBRARY_TAB_ORDER,
                    settings = appViewModel<DesktopPreferencesViewModel>(),
                    onBack = nav::back,
                )
            }
        }
}

@Composable
private fun SettingsEntryBody(nav: INavigationManager) {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    val diagnostics = remember(koin) { koin.get<DesktopSettingsDiagnostics>() }
    val presenter = appViewModel<ClientSettingsViewModel>()
    val preferences = appViewModel<DesktopPreferencesViewModel>()
    val state by presenter.state.collectAsState()
    val context = LocalPlatformContext.current
    SettingsDesktopScreen(
        preferences = preferences,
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
