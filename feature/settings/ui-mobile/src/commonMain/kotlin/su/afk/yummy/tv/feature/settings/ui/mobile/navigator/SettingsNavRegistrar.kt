package su.afk.yummy.tv.feature.settings.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.IMobileSettingsEntry
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsDetailsSectionsMobileScreen
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsHomeBlocksMobileScreen
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsLibraryTabOrderMobileScreen
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsMobileCategoryScreen
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsMobileScreen
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination

class SettingsNavRegistrar() : IMobileSettingsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<SettingsDestination> {
                val viewModel = appViewModel<SettingsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SettingsMobileScreen(
                        state = state,
                        effect = effect,
                        onEvent = onEvent,
                    )
                }
            }
            entry<SettingsCategoryDestination> { dest ->
                val viewModel = appViewModel<SettingsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SettingsMobileCategoryScreen(
                        category = dest.category,
                        state = state,
                        effect = effect,
                        onEvent = onEvent,
                    )
                }
            }
            entry<SettingsHomeBlocksDestination> {
                val viewModel = appViewModel<SettingsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SettingsHomeBlocksMobileScreen(
                        state = state,
                        effect = effect,
                        onEvent = onEvent,
                    )
                }
            }
            entry<SettingsDetailsSectionsDestination> {
                val viewModel = appViewModel<SettingsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SettingsDetailsSectionsMobileScreen(
                        state = state,
                        effect = effect,
                        onEvent = onEvent,
                    )
                }
            }
            entry<SettingsLibraryTabOrderDestination> {
                val viewModel = appViewModel<SettingsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SettingsLibraryTabOrderMobileScreen(
                        state = state,
                        effect = effect,
                        onEvent = onEvent,
                    )
                }
            }
        }
}
