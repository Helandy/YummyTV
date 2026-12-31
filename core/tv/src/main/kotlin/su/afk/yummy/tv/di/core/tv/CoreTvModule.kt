package su.afk.yummy.tv.di.core.tv

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.tv.DeviceAwareTvIntegration
import su.afk.yummy.tv.core.tv.HomeFeedRefreshScheduler
import su.afk.yummy.tv.core.tv.HomeFeedRefreshWorker
import su.afk.yummy.tv.core.tv.PreviewChannelManager
import su.afk.yummy.tv.core.tv.TvIntegration
import su.afk.yummy.tv.core.tv.WatchNextManager
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.tv.artwork.TvArtworkStore

val coreTvModule = module {
    single { DeviceAwareTvIntegration(context = get(), real = lazy { get() }) }
    single { HomeFeedRefreshScheduler(context = get()) }
    factory<ListenableWorker>(
        named(HomeFeedRefreshWorker::class.java.name),
    ) { (appContext: Context, params: WorkerParameters) ->
        HomeFeedRefreshWorker(
            appContext = appContext,
            params = params,
            channelContentProvider = get(),
            previewChannelManager = lazy { get() },
            widgetRefresher = get(),
        )
    }
    single { TvArtworkStore(context = get(), okHttpClient = get()) }
    single { PreviewChannelManager(context = get(), artworkStore = get()) }
    single {
        TvIntegration(
            watchProgressStore = get(),
            watchNextManager = get(),
            previewChannelManager = get(),
            channelContentProvider = get(),
            settingsStore = get(),
            errorCoroutineAnalytics = get(),
            ioApplicationScope = get(named("IoApplicationScope")),
        )
    }
    single { WatchNextManager(context = get(), thumbnailResolver = get()) }
    single<ITvIntegration> { get<DeviceAwareTvIntegration>() }
}
