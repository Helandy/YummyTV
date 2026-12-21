package su.afk.yummy.tv.feature.posts.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.IDesktopPostsEntry
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.posts.ui.desktop.navigator.PostsDesktopNavRegistrar
import su.afk.yummy.tv.feature.posts.navigator.PostsNavigator

val featurePostsDesktopUiModule = module {
    factory { PostsDesktopNavRegistrar() }
    factory<IDesktopPostsEntry> { get<PostsDesktopNavRegistrar>() }
    factory { PostsNavigator() }
    single<IPostsNavigator> { get<PostsNavigator>() }
}
