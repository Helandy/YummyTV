package su.afk.yummy.tv.feature.bloggers.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.ITvBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.ui.tv.navigator.BloggerVideosNavRegistrar

val featureBloggersUiTvModule = module {
    factory { BloggerVideosNavRegistrar() }
    factory<ITvBloggerVideosEntry> { get<BloggerVideosNavRegistrar>() }
}
