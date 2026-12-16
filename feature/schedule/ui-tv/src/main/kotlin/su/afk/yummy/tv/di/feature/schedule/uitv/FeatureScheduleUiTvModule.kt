package su.afk.yummy.tv.di.feature.schedule.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.schedule.ITvScheduleEntry
import su.afk.yummy.tv.feature.schedule.tv.navigator.ScheduleNavRegistrar

val featureScheduleUiTvModule = module {
    factory { ScheduleNavRegistrar() }
    factory<ITvScheduleEntry> { get<ScheduleNavRegistrar>() }
}
