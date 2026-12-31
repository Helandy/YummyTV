package su.afk.yummy.tv.di.feature.schedule.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.schedule.di.ScheduleDataModule
import su.afk.yummy.tv.data.schedule.network.YaniScheduleApi
import su.afk.yummy.tv.domain.schedule.repository.AnimeScheduleRepository

val featureScheduleDataModule = module {
    single<YaniScheduleApi> { ScheduleDataModule.provideYaniScheduleApi(clientProvider = get(), fallback = get()) }
    single<AnimeScheduleRepository> {
        ScheduleDataModule.provideScheduleRepository(
            api = get(),
            scheduleStore = get(),
            settingsStore = get(),
        )
    }
}
