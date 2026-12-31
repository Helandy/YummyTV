package su.afk.yummy.tv.core.network.yani

import io.ktor.client.request.HttpRequestBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences

class YaniRequestHeaderCache(
    private val settingsStore: YaniAccountSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val imageFormatSupport: ImageFormatSupport?,
    scope: CoroutineScope,
    private val applicationTokens: Flow<String> = settingsStore.yaniApplicationToken,
    initialApplicationToken: String? = null,
    private val fallbackApplicationToken: () -> String = { "" },
    private val fallbackLanguage: () -> String = { "" },
) {
    private val applicationToken = applicationTokens.stateIn(scope, SharingStarted.Eagerly, initialApplicationToken)
    private val imageAcceptMutex = Mutex()

    @Volatile
    private var imageAcceptLoaded = false
    private var imageAccept: String? = null

    /** Учитываем смену сессии и языка уже в первом запросе после изменения настроек. */
    suspend fun applyTo(request: HttpRequestBuilder) {
        val token = (applicationToken.value ?: applicationTokens.first()).trim().ifBlank {
            fallbackApplicationToken().trim()
        }
        val language = settingsStore.yaniContentLanguage.first().apiCode.ifBlank { fallbackLanguage() }
        request.applyYaniHeaders(token, language, yaniAuthPreferences.refreshToken.first().trim())
    }

    /** Проба декодирует эталонные картинки и дорога, поэтому считается один раз за жизнь процесса. */
    suspend fun imageAccept(): String? {
        if (imageAcceptLoaded) return imageAccept
        return imageAcceptMutex.withLock {
            if (!imageAcceptLoaded) {
                imageAccept = yaniImageAccept(avifSupported = imageFormatSupport?.isAvifSupported() == true)
                imageAcceptLoaded = true
            }
            imageAccept
        }
    }
}
