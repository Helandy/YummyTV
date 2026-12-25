package su.afk.yummy.tv.di.source.fenix.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.source.fenix.data.network.FenixApi
import su.afk.yummy.tv.source.fenix.data.repository.FenixRepositoryImpl
import su.afk.yummy.tv.source.fenix.domain.repository.FenixRepository

val sourceFenixDataModule = module {
    factory { FenixApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { FenixRepositoryImpl(api = get()) }
    single<FenixRepository> { get<FenixRepositoryImpl>() }
}
