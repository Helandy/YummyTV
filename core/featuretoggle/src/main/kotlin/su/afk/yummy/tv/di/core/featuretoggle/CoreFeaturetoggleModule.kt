package su.afk.yummy.tv.di.core.featuretoggle

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleRefreshCoordinator
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleVersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleInitializer
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.varioqub.VarioqubFeatureToggleInitializer
import su.afk.yummy.tv.core.featuretoggle.varioqub.VarioqubFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.varioqub.VarioqubFeatureToggleState

val coreFeaturetoggleModule = module {
    single { FeatureToggleRefreshCoordinator(featureToggleInitializer = get()) }
    single { FeatureToggleVersionSupportChecker(
            featureToggleProvider = get(),
            versionName = get(named("appVersionName")),
            analyticsTracker = get(),
        ) }
    single { VarioqubFeatureToggleInitializer(featureToggleState = get(), analyticsTracker = get()) }
    single { VarioqubFeatureToggleProvider(featureToggleState = get()) }
    single { VarioqubFeatureToggleState() }
    single<FeatureToggleInitializer> { get<VarioqubFeatureToggleInitializer>() }
    single<FeatureToggleProvider> { get<VarioqubFeatureToggleProvider>() }
    single<VersionSupportChecker> { get<FeatureToggleVersionSupportChecker>() }
    single<FeatureToggleUpdateObserver> { get<VarioqubFeatureToggleState>() }
}
