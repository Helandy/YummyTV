package su.afk.yummy.tv.ios.di

import org.koin.core.module.Module
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.network.di.iosNetworkClientsModule
import su.afk.yummy.tv.core.preferences.settings.datastore.iosPreferencesModule
import su.afk.yummy.tv.core.storage.di.iosStorageModule
import su.afk.yummy.tv.di.core.navigation.coreNavigationModule

/**
 * Полный граф зависимостей Koin для iOS-приложения:
 * core (preferences, storage, network, navigation) + platform stubs + все 22 feature-модуля.
 */
fun iosMainArchitectureModules(
    userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
): List<Module> = listOf(
    iosPreferencesModule(userDefaults = userDefaults),
    iosStorageModule(),
    iosNetworkClientsModule(),
    coreNavigationModule,
    iosPlatformModule(userDefaults = userDefaults),
) + iosFeatureDataAndDomainModules() +
    iosFeaturePresentationModules() +
    iosFeatureUiModules()
