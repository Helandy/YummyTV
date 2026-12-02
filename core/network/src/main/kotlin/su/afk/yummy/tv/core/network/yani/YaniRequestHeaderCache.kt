package su.afk.yummy.tv.core.network.yani

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences

internal class YaniRequestHeaderCache(
    private val settingsStore: YaniAccountSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val imageFormatSupport: ImageFormatSupport,
    private val scope: CoroutineScope,
) {
    private val initialLoadMutex = Mutex()
    private val imageAcceptMutex = Mutex()

    @Volatile
    private var imageAcceptLoaded = false

    @Volatile
    private var imageAccept: String? = null

    @Volatile
    private var loaded = false

    @Volatile
    private var applicationToken = ""

    init {
        scope.launch {
            settingsStore.yaniApplicationToken.collectLatest { token ->
                applicationToken = token
            }
        }
    }

    suspend fun current(): YaniRequestHeaders {
        if (!loaded) loadInitialValues()
        return YaniRequestHeaders(
            applicationToken = applicationToken,
            refreshToken = yaniAuthPreferences.refreshToken.first(),
            // Язык читаем из хранилища на каждый запрос: кэшированное поле отставало от смены языка,
            // и первый запрос после неё уходил со старым заголовком Lang.
            contentLanguageCode = settingsStore.yaniContentLanguage.first().apiCode,
        )
    }

    /** Проба декодирует эталонные картинки и дорога, поэтому считается один раз за жизнь процесса. */
    suspend fun imageAccept(): String? {
        if (imageAcceptLoaded) return imageAccept
        return imageAcceptMutex.withLock {
            if (!imageAcceptLoaded) {
                imageAccept = yaniImageAccept(avifSupported = imageFormatSupport.isAvifSupported())
                imageAcceptLoaded = true
            }
            imageAccept
        }
    }

    private suspend fun loadInitialValues() {
        initialLoadMutex.withLock {
            if (loaded) return
            applicationToken = settingsStore.yaniApplicationToken.first()
            loaded = true
        }
    }
}

internal data class YaniRequestHeaders(
    val applicationToken: String,
    val refreshToken: String,
    val contentLanguageCode: String,
)
