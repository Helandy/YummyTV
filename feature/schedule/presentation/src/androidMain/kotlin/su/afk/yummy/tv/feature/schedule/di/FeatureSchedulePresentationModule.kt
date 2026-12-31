package su.afk.yummy.tv.feature.schedule.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.schedule.deeplink.ScheduleDeepLinkResolver
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleNavigator

val featureSchedulePresentationModule = module {
    includes(featureScheduleCommonPresentationModule, scheduleTimelineModule)
    factory {
        ScheduleDeepLinkResolver(
            navManager = get(),
            scheduleNavigator = get(),
            interfaceModePreferences = get(),
        )
    }
    factory { ScheduleNavigator() }
    single<IScheduleNavigator> { get<ScheduleNavigator>() }
    factory<DeepLinkResolver>(named("FeatureSchedulePresentation.bindScheduleDeepLinkResolver")) {
        get<ScheduleDeepLinkResolver>()
    }
}
