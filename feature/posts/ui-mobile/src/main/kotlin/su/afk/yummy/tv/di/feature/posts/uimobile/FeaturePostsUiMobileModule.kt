package su.afk.yummy.tv.di.feature.posts.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.IMobilePostsEntry
import su.afk.yummy.tv.feature.posts.mobile.navigator.PostsNavRegistrar

val featurePostsUiMobileModule = module {
    factory { PostsNavRegistrar() }
    factory<IMobilePostsEntry> { get<PostsNavRegistrar>() }
}
