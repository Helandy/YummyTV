package su.afk.yummy.tv.di.source.availability.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.source.availability.data.repository.AvailabilityRepositoryImpl
import su.afk.yummy.tv.source.availability.domain.repository.AvailabilityRepository

val sourceAvailabilityDataModule = module {
    single { AvailabilityRepositoryImpl(staticMirrorSources = getAll<StaticMirrorAvailabilitySource>().toSet()) }
    single<AvailabilityRepository> { get<AvailabilityRepositoryImpl>() }
}
