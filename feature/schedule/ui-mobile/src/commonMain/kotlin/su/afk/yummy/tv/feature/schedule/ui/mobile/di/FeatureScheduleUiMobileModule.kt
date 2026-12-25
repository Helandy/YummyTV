package su.afk.yummy.tv.feature.schedule.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.schedule.IMobileScheduleEntry
import su.afk.yummy.tv.feature.schedule.ui.mobile.navigator.ScheduleNavRegistrar

val featureScheduleUiMobileModule = module {
    factory { ScheduleNavRegistrar() }
    factory<IMobileScheduleEntry> { get<ScheduleNavRegistrar>() }
}
