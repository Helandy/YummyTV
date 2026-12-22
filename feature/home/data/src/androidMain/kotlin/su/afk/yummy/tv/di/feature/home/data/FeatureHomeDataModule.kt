package su.afk.yummy.tv.di.feature.home.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.tv.api.TvChannelContentProvider
import su.afk.yummy.tv.data.home.tv.HomeTvChannelContentProvider
import su.afk.yummy.tv.data.home.utils.sectionTitle

val featureHomeDataModule = module {
    factory { HomeTvChannelContentProvider(getHomeFeed = get(), refreshHomeFeed = get()) }
    single<TvChannelContentProvider> { get<HomeTvChannelContentProvider>() }
    includes(featureHomeCommonDataModule { get<StringProvider>()::sectionTitle })
}
