package su.afk.yummy.tv.di.feature.bloggers.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.IMobileBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.mobile.navigator.BloggerVideosNavRegistrar

val featureBloggersUiMobileModule = module {
    factory { BloggerVideosNavRegistrar() }
    factory<IMobileBloggerVideosEntry> { get<BloggerVideosNavRegistrar>() }
}
