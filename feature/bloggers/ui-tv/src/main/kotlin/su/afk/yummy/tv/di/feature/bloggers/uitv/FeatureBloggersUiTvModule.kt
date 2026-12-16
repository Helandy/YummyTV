package su.afk.yummy.tv.di.feature.bloggers.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.ITvBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.tv.navigator.BloggerVideosNavRegistrar

val featureBloggersUiTvModule = module {
    factory { BloggerVideosNavRegistrar() }
    factory<ITvBloggerVideosEntry> { get<BloggerVideosNavRegistrar>() }
}
