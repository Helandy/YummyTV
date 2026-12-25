package su.afk.yummy.tv.ios.di

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import org.koin.dsl.koinApplication
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileNavigationHolder
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.playersetup.PlayerSetupViewModel
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.settings.SettingsViewModel

class IosModulesTest {
    @Test
    fun koinGraphResolvesMobileMainGraphAndRootViewModels() {
        val suiteName = "IosModulesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        val app = koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules(userDefaults = defaults))
        }
        try {
            val koin = app.koin
            assertNotNull(koin.get<MobileMainGraph>())
            val holder = koin.get<MobileNavigationHolder>()
            assertEquals(24, holder.registrars.size)
            assertNotNull(koin.get<AppInterfaceModePreferences>())
            assertNotNull(koin.get<MainViewModel>())
            assertNotNull(koin.get<PlayerSetupViewModel>())
            assertNotNull(koin.get<HomeViewModel>())
            assertNotNull(koin.get<CatalogViewModel>())
            assertNotNull(koin.get<LibraryViewModel>())
            assertNotNull(koin.get<ScheduleViewModel>())
            assertNotNull(koin.get<AccountViewModel>())
            assertNotNull(koin.get<SettingsViewModel>())
            assertNotNull(koin.get<PlayerViewModel.Factory>())
            assertNotNull(koin.get<PlayerStreamRepository>())
            assertNotNull(koin.get<AllohaTrackPreferenceRepository>())
            assertNotNull(koin.get<WatchProgressRepository>())
        } finally {
            app.close()
            defaults.removePersistentDomainForName(suiteName)
        }
    }

    @Test
    fun mainViewModelOpensPlayerSetupOnlyOnFirstLaunch() {
        val suiteName = "IosModulesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        try {
            val firstLaunchApp = koinApplication {
                allowOverride(false)
                modules(iosMainArchitectureModules(userDefaults = defaults))
            }
            try {
                val nav = firstLaunchApp.koin.get<INavigationManager>()
                firstLaunchApp.koin.get<MainViewModel>()
                assertEquals(PlayerSetupDestination, nav.backStack.lastOrNull())
            } finally {
                firstLaunchApp.close()
            }

            val secondLaunchApp = koinApplication {
                allowOverride(false)
                modules(iosMainArchitectureModules(userDefaults = defaults))
            }
            try {
                val nav = secondLaunchApp.koin.get<INavigationManager>()
                secondLaunchApp.koin.get<MainViewModel>()
                assertNotEquals(PlayerSetupDestination, nav.backStack.lastOrNull())
            } finally {
                secondLaunchApp.close()
            }
        } finally {
            defaults.removePersistentDomainForName(suiteName)
        }
    }
}
