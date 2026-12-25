package su.afk.yummy.tv.feature.posts.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.ITvPostsEntry
import su.afk.yummy.tv.feature.posts.ui.tv.navigator.PostsNavRegistrar

val featurePostsUiTvModule = module {
    factory { PostsNavRegistrar() }
    factory<ITvPostsEntry> { get<PostsNavRegistrar>() }
}
