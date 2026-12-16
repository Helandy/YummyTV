package su.afk.yummy.tv.core.tv

import android.content.Context
import android.content.res.Configuration
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.Lazy
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.widget.HomeScreenWidgetRefresher
import su.afk.yummy.tv.core.tv.api.TvChannelContentProvider

/**
 * Периодически обновляет ленту главной из сети и заодно перерисовывает виджеты рабочего стола,
 * чтобы они не устаревали, пока приложение закрыто.
 */
@HiltWorker
class HomeFeedRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val channelContentProvider: TvChannelContentProvider,
    private val previewChannelManager: Lazy<PreviewChannelManager>,
    private val widgetRefresher: HomeScreenWidgetRefresher,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val result = runSuspendCatching { channelContentProvider.refresh() }
        widgetRefresher.refresh()
        return result.fold(
            onSuccess = {
                // The same TV guard as DeviceAwareTvIntegration: never touch TvProvider on mobile.
                val isTv = applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
                    Configuration.UI_MODE_TYPE_TELEVISION
                if (isTv) {
                    runSuspendCatching {
                        val manager = previewChannelManager.get()
                        if (withContext(Dispatchers.IO) { manager.checkBrowsable() }) {
                            manager.syncNewContent(channelContentProvider.newReleases())
                        }
                    }
                }
                Result.success()
            },
            onFailure = { Result.retry() },
        )
    }
}
