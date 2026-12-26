package su.afk.yummy.tv.core.featuretoggle.ios

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.featuretoggle.DelegatingFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleState
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleVersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.api.DefaultFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker

fun iosFeatureToggleModule(
    bridge: IosVarioqubBridge?,
    isDebug: Boolean,
): Module = module {
    single { FeatureToggleState() }
    single {
        IosFeatureToggleInitializer(
            bridge = bridge,
            featureToggleState = get(),
            analyticsTracker = get(),
            isDebug = isDebug,
        )
    }
    single<FeatureToggleProvider> {
        if (bridge == null) {
            DefaultFeatureToggleProvider
        } else {
            DelegatingFeatureToggleProvider(
                backend = IosVarioqubBackend(bridge),
                featureToggleState = get(),
            )
        }
    }
    single<FeatureToggleUpdateObserver> { get<FeatureToggleState>() }
    single<VersionSupportChecker> {
        FeatureToggleVersionSupportChecker(
            featureToggleProvider = get(),
            versionName = get(named("appVersionName")),
            analyticsTracker = get(),
        )
    }
}
