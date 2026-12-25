package su.afk.yummy.tv.di.source.moon.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.source.moon.data.network.MoonApi
import su.afk.yummy.tv.source.moon.data.repository.MoonRepositoryImpl
import su.afk.yummy.tv.source.moon.domain.repository.MoonRepository

val sourceMoonDataModule = module {
    factory { MoonApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { MoonRepositoryImpl(api = get()) }
    single<MoonRepository> { get<MoonRepositoryImpl>() }
}
