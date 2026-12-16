package su.afk.yummy.tv.feature.schedule.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.schedule.deeplink.ScheduleDeepLinkResolver
import su.afk.yummy.tv.feature.schedule.mapper.toTimelineUi
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleNavigator
import java.time.Instant
import java.time.ZoneId

val featureSchedulePresentationModule = module {
    includes(featureScheduleCommonPresentationModule)
    factory {
        val appClock = get<AppClock>()
        ScheduleTimelineBuilder { days, selected, allowed ->
            val zone = ZoneId.systemDefault()
            days.toTimelineUi(
                zone = zone,
                now = Instant.ofEpochMilli(appClock.nowMillis()).atZone(zone),
                selectedEpochDay = selected,
                allowedAnimeIds = allowed,
            )
        }
    }
    factory {
        ScheduleDeepLinkResolver(
            navManager = get(),
            scheduleNavigator = get(),
            interfaceModePreferences = get(),
        )
    }
    factory { ScheduleNavigator() }
    single<IScheduleNavigator> { get<ScheduleNavigator>() }
    factory<DeepLinkResolver>(named("FeatureSchedulePresentation.bindScheduleDeepLinkResolver")) { get<ScheduleDeepLinkResolver>() }
}
