package su.afk.yummy.tv.feature.posts.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.IMobilePostsEntry
import su.afk.yummy.tv.feature.posts.ui.mobile.navigator.PostsNavRegistrar

val featurePostsUiMobileModule = module {
    factory { PostsNavRegistrar() }
    factory<IMobilePostsEntry> { get<PostsNavRegistrar>() }
}
