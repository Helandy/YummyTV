package su.afk.yummy.tv.feature.schedule.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.schedule.ITvScheduleEntry
import su.afk.yummy.tv.feature.schedule.ui.tv.navigator.ScheduleNavRegistrar

val featureScheduleUiTvModule = module {
    factory { ScheduleNavRegistrar() }
    factory<ITvScheduleEntry> { get<ScheduleNavRegistrar>() }
}
