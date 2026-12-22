package su.afk.yummy.tv.di.feature.bloggers.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.bloggers.network.YaniBloggerVideosApi
import su.afk.yummy.tv.data.bloggers.repository.YaniBloggerVideosRepository
import su.afk.yummy.tv.domain.bloggers.repository.BloggerVideosRepository

val featureBloggersDataModule = module {
    factory { YaniBloggerVideosApi(clientProvider = get<YaniClientProvider>()::get, base = YANI_BASE_URL) }
    factory { YaniBloggerVideosRepository(api = get(), cache = get()) }
    single<BloggerVideosRepository> { get<YaniBloggerVideosRepository>() }
}
