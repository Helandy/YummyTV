package su.afk.yummy.tv.di.feature.posts.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.posts.network.YaniPostsApi
import su.afk.yummy.tv.data.posts.repository.YaniPostsRepository
import su.afk.yummy.tv.domain.posts.repository.PostsRepository

val featurePostsDataModule = module {
    factory { YaniPostsApi(clientProvider = get<YaniClientProvider>()::get, base = YANI_BASE_URL) }
    factory { YaniPostsRepository(api = get(), cache = get()) }
    factory<PostsRepository> { get<YaniPostsRepository>() }
}
