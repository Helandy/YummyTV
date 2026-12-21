package su.afk.yummy.tv.feature.schedule.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.schedule.IDesktopScheduleEntry
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.schedule.ui.desktop.navigator.ScheduleDesktopNavRegistrar
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleNavigator

val featureScheduleDesktopUiModule = module {
    factory { ScheduleDesktopNavRegistrar() }
    factory<IDesktopScheduleEntry> { get<ScheduleDesktopNavRegistrar>() }
    factory { ScheduleNavigator() }
    single<IScheduleNavigator> { get<ScheduleNavigator>() }
}
