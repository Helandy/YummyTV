package su.afk.yummy.tv.di.feature.schedule.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.schedule.IMobileScheduleEntry
import su.afk.yummy.tv.feature.schedule.mobile.navigator.ScheduleNavRegistrar

val featureScheduleUiMobileModule = module {
    factory { ScheduleNavRegistrar() }
    factory<IMobileScheduleEntry> { get<ScheduleNavRegistrar>() }
}
