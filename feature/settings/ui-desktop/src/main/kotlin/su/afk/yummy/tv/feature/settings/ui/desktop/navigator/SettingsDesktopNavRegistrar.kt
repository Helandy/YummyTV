package su.afk.yummy.tv.feature.settings.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.IDesktopSettingsEntry
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.ui.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.settings.ui.desktop.category.SettingsCategoryDesktopScreen
import su.afk.yummy.tv.feature.settings.ui.desktop.detailssections.SettingsDetailsSectionsDesktopScreen
import su.afk.yummy.tv.feature.settings.ui.desktop.homeblocks.SettingsHomeBlocksDesktopScreen
import su.afk.yummy.tv.feature.settings.ui.desktop.librarytaborder.SettingsLibraryTabOrderDesktopScreen
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination

class SettingsDesktopNavRegistrar : IDesktopSettingsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<SettingsDestination> {
                val vm = appViewModel<SettingsViewModel>()
                val state by vm.state.collectAsState()
                SettingsDesktopScreen(state, vm.effect, vm::setEvent)
            }
            entry<SettingsCategoryDestination> { dest ->
                val client = appViewModel<ClientSettingsViewModel>()
                val vm = appViewModel<SettingsViewModel>()
                val state by vm.state.collectAsState()
                val options by client.state.collectAsState()
                SettingsCategoryDesktopScreen(dest.category, state, vm::setEvent, options, client.effect, client::onEvent)
            }
            entry<SettingsHomeBlocksDestination> {
                val vm = appViewModel<SettingsViewModel>()
                val state by vm.state.collectAsState()
                SettingsHomeBlocksDesktopScreen(state, vm.effect, vm::setEvent)
            }
            entry<SettingsDetailsSectionsDestination> {
                val vm = appViewModel<SettingsViewModel>()
                val state by vm.state.collectAsState()
                SettingsDetailsSectionsDesktopScreen(state, vm.effect, vm::setEvent)
            }
            entry<SettingsLibraryTabOrderDestination> {
                val vm = appViewModel<SettingsViewModel>()
                val state by vm.state.collectAsState()
                SettingsLibraryTabOrderDesktopScreen(state, vm.effect, vm::setEvent)
            }
        }
}
