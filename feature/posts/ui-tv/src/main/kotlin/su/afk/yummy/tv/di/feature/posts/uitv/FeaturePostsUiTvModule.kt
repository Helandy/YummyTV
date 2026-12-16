package su.afk.yummy.tv.di.feature.posts.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.ITvPostsEntry
import su.afk.yummy.tv.feature.posts.tv.navigator.PostsNavRegistrar

val featurePostsUiTvModule = module {
    factory { PostsNavRegistrar() }
    factory<ITvPostsEntry> { get<PostsNavRegistrar>() }
}
