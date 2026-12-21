package su.afk.yummy.tv.feature.bloggers.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.bloggers.IDesktopBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.ui.desktop.navigator.BloggerVideosDesktopNavRegistrar
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosNavigator

val featureBloggersDesktopUiModule = module {
    factory { BloggerVideosDesktopNavRegistrar() }
    factory<IDesktopBloggerVideosEntry> { get<BloggerVideosDesktopNavRegistrar>() }
    factory { BloggerVideosNavigator() }
    single<IBloggerVideosNavigator> { get<BloggerVideosNavigator>() }
}
