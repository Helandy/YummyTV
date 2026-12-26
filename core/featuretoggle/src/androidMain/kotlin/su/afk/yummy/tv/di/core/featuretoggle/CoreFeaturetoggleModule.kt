package su.afk.yummy.tv.di.core.featuretoggle

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.featuretoggle.DelegatingFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleRefreshCoordinator
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleState
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleVersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleInitializer
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.varioqub.VarioqubBackend
import su.afk.yummy.tv.core.featuretoggle.varioqub.VarioqubFeatureToggleInitializer

val coreFeaturetoggleModule = module {
    single { FeatureToggleRefreshCoordinator(featureToggleInitializer = get()) }
    single {
        FeatureToggleVersionSupportChecker(
            featureToggleProvider = get(),
            versionName = get(named("appVersionName")),
            analyticsTracker = get(),
        )
    }
    single {
        VarioqubFeatureToggleInitializer(
            featureToggleState = get(),
            analyticsTracker = get(),
            isDebug = get(named("isDebug")),
        )
    }
    single {
        DelegatingFeatureToggleProvider(
            backend = VarioqubBackend,
            featureToggleState = get(),
        )
    }
    single { FeatureToggleState() }
    single<FeatureToggleInitializer> { get<VarioqubFeatureToggleInitializer>() }
    single<FeatureToggleProvider> { get<DelegatingFeatureToggleProvider>() }
    single<VersionSupportChecker> { get<FeatureToggleVersionSupportChecker>() }
    single<FeatureToggleUpdateObserver> { get<FeatureToggleState>() }
}
