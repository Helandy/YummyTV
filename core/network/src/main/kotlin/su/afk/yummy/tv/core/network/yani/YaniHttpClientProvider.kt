package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings

class YaniHttpClientProvider(
    private val settingsStore: YaniAccountSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val okHttpClient: OkHttpClient,
    private val apiConfig: YaniApiConfig,
    private val logRecordingSettings: AppLogRecordingSettings,
    private val imageFormatSupport: ImageFormatSupport,
    private val contactTracker: YaniContactTracker,
    private val quotaTracker: YaniQuotaTracker = YaniQuotaTracker(),
    private val scope: CoroutineScope,
) : YaniClientProvider {
    private val mutex = Mutex()

    @Volatile
    private var client: HttpClient? = null

    override suspend fun get(): HttpClient {
        client?.let { return it }
        return mutex.withLock {
            client?.let { return it }
            withContext(Dispatchers.IO) {
                buildYaniHttpClient(
                    settingsStore,
                    yaniAuthPreferences,
                    okHttpClient,
                    scope,
                    apiConfig,
                    logRecordingSettings,
                    imageFormatSupport,
                    contactTracker,
                    quotaTracker,
                )
            }.also { client = it }
        }
    }
}
