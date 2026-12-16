package su.afk.yummy.tv.data.videodownload.repository

import android.content.Context
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.preferences.settings.VideoExportSettingsStore
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.data.videodownload.R
import su.afk.yummy.tv.data.videodownload.worker.VideoExportAnalytics
import su.afk.yummy.tv.data.videodownload.worker.logDownloadWarning

internal fun createAndroidVideoDownloadExportRepository(
    context: Context,
    settingsStore: VideoExportSettingsStore,
    store: VideoDownloadStorage,
    analytics: VideoExportAnalytics,
    analyticsTracker: AnalyticsTracker,
): DefaultVideoDownloadExportRepository = DefaultVideoDownloadExportRepository(
    settingsStore = settingsStore,
    store = store,
    files = AndroidVideoExportFiles(context, analytics, analyticsTracker),
    work = AndroidVideoWorkScheduler(context),
    onSelected = analytics::reportDirectorySelected,
    onEnqueued = analytics::reportEnqueued,
    onCancelled = analytics::reportCancelled,
    onAccessLost = {
        analyticsTracker.logDownloadWarning { "Auto export skipped: no access to export directory" }
        analytics.reportDirectoryRejected(reason = "access_lost")
    },
    stoppedMessage = { context.getString(R.string.video_export_worker_stopped) },
)
