package su.afk.yummy.tv.ios.di

import org.koin.core.module.Module
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.analytics.ios.iosAnalyticsModule
import su.afk.yummy.tv.core.featuretoggle.ios.iosFeatureToggleModule
import su.afk.yummy.tv.core.network.di.iosNetworkClientsModule
import su.afk.yummy.tv.core.preferences.settings.datastore.iosPreferencesModule
import su.afk.yummy.tv.core.storage.di.iosStorageModule
import su.afk.yummy.tv.di.core.navigation.coreNavigationModule
import su.afk.yummy.tv.ios.IosPlatformBridges

/**
 * Полный граф зависимостей Koin для iOS-приложения:
 * core (analytics, featuretoggle, preferences, storage, network, navigation) + platform + все 22 feature-модуля.
 */
fun iosMainArchitectureModules(
    userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    bridges: IosPlatformBridges = IosPlatformBridges.NoOp,
): List<Module> = listOf(
    iosAnalyticsModule(
        bridge = bridges.appMetricaBridge,
        isDebug = bridges.isDebug,
    ),
    iosFeatureToggleModule(
        bridge = bridges.varioqubBridge,
        isDebug = bridges.isDebug,
    ),
    iosPreferencesModule(userDefaults = userDefaults),
    iosStorageModule(includeDefaultMutationScheduler = false),
    iosNetworkClientsModule(),
    coreNavigationModule,
    iosPlatformModule(userDefaults = userDefaults, isDebug = bridges.isDebug),
) + iosFeatureDataAndDomainModules() +
    iosFeaturePresentationModules() +
    iosFeatureUiModules()
