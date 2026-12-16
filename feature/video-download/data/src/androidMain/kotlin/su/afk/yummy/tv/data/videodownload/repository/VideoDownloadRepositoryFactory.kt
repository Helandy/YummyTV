package su.afk.yummy.tv.data.videodownload.repository

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.data.videodownload.R
import su.afk.yummy.tv.data.videodownload.cache.VideoDownloadCacheProvider
import su.afk.yummy.tv.data.videodownload.cache.downloadResourcePrefixes
import su.afk.yummy.tv.data.videodownload.notification.VideoDownloadNotificationService
import su.afk.yummy.tv.data.videodownload.strategy.DownloadPlayerStrategyResolver
import su.afk.yummy.tv.data.videodownload.worker.VideoDownloadAnalytics

@OptIn(UnstableApi::class)
internal fun createAndroidVideoDownloadRepository(
    context: Context,
    store: VideoDownloadStorage,
    cacheProvider: VideoDownloadCacheProvider,
    notificationService: VideoDownloadNotificationService,
    analytics: VideoDownloadAnalytics,
    strategyResolver: DownloadPlayerStrategyResolver,
    settings: VideoDownloadSettingsStore,
): DefaultVideoDownloadRepository = DefaultVideoDownloadRepository(
    store = store,
    settings = settings,
    work = AndroidVideoWorkScheduler(context),
    showPaused = notificationService::showPaused,
    dismissNotification = notificationService::cancel,
    reportEnqueued = analytics::reportEnqueued,
    scheme = { strategyResolver.cacheKeyScheme(it.iframeUrl, it.playerName, it.quality.url) },
    stoppedMessage = { context.getString(R.string.video_download_worker_stopped) },
    removeCachedResources = { cacheKey ->
        runCatching { cacheProvider.cache.removeResource(cacheKey) }
        val resourcePrefixes = downloadResourcePrefixes(cacheKey)
        cacheProvider.cache.keys
            .filter { key -> resourcePrefixes.any(key::startsWith) }
            .forEach { key -> runCatching { cacheProvider.cache.removeResource(key) } }
    },
)
