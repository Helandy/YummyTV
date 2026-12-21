package su.afk.yummy.tv.feature.bloggers.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.IMobileBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.ui.mobile.navigator.BloggerVideosNavRegistrar

val featureBloggersUiMobileModule = module {
    factory { BloggerVideosNavRegistrar() }
    factory<IMobileBloggerVideosEntry> { get<BloggerVideosNavRegistrar>() }
}
