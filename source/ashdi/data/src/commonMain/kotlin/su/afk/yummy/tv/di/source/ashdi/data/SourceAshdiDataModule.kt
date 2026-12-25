package su.afk.yummy.tv.di.source.ashdi.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.source.ashdi.data.network.AshdiApi
import su.afk.yummy.tv.source.ashdi.data.repository.AshdiRepositoryImpl
import su.afk.yummy.tv.source.ashdi.domain.repository.AshdiRepository

val sourceAshdiDataModule = module {
    factory { AshdiApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AshdiRepositoryImpl(api = get()) }
    single<AshdiRepository> { get<AshdiRepositoryImpl>() }
}
