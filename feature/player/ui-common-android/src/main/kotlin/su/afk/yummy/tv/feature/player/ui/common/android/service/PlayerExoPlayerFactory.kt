package su.afk.yummy.tv.feature.player.ui.common.android.service

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerLoadControlFactory
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerQualitySignals
import su.afk.yummy.tv.feature.player.ui.common.android.utils.videoEffects

/** Собирает ExoPlayer сервиса: трек-селектор, декодеры, источники, буфер и аудио-фокус. */
@OptIn(UnstableApi::class)
internal class PlayerExoPlayerFactory(
    private val playbackConfig: PlayerPlaybackConfig,
    private val settingsStore: PlayerSettingsStore,
    private val analyticsTracker: AnalyticsTracker,
    private val qualitySignals: PlayerQualitySignals,
) {
    /**
     * @param enhancementMode режим улучшения видео, с которым собирается плеер; по умолчанию — по сохранённой
     *   настройке. Пересборка после выключения передаёт [VideoEnhancementMode.OFF] явно, не полагаясь на DataStore.
     */
    fun create(
        context: Context,
        enhancementMode: VideoEnhancementMode? = null,
    ): PlayerExoPlayerBundle {
        val startupSettings = readStartupSettings(includeEnhancementMode = enhancementMode == null)
        val resolvedEnhancementMode = enhancementMode ?: startupSettings.enhancementMode
        val isLowRamDevice = context.isLowRamDevice()
        val trackSelector = DefaultTrackSelector(context).apply {
            // На слабых устройствах отдаём выбор битрейта адаптивному алгоритму вместо
            // принудительного максимума: меньше нагрузка на декодер и на буфер по памяти.
            setParameters(
                buildUponParameters().setForceHighestSupportedBitrate(!isLowRamDevice),
            )
        }
        // enableDecoderFallback: если аппаратный AVC-декодер не может инициализироваться
        // (например NO_MEMORY при config/start на некоторых устройствах/прошивках), без этого
        // флага Media3 просто кидает ошибку вместо попытки со следующим декодером в списке -
        // а для Alloha это уводит в бесконечный fresh-session recovery loop, каждый раз
        // упирающийся в тот же самый сломанный железный декодер.
        val renderersFactory = PlayerRenderersFactory(context, playbackConfig)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(emulatorSoftwareFirstSelector())
        val bufferProfile = startupSettings.bufferProfile
        val exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(playbackConfig.dataSourceFactory())
                    .setLoadErrorHandlingPolicy(PlayerLoadErrorHandlingPolicy(playbackConfig)),
            )
            .setLoadControl(PlayerLoadControlFactory.create(bufferProfile))
            // Фокус нужен, чтобы чужая музыка вставала на паузу при старте серии, а звонок или
            // навигатор ставили на паузу/приглушали нас. MOVIE, а не SPEECH: при duck-потере
            // ExoPlayer приглушает звук вместо паузы. Второй аргумент — handleAudioFocus.
            .setAudioAttributes(MEDIA_AUDIO_ATTRIBUTES, !startupSettings.audioFocusDisabled)
            .setHandleAudioBecomingNoisy(true)
            // release() ждёт закрытия GL-конвейера эффектов: он отпускает поверхность вывода в своём потоке (Media3
            // даёт ему до 500 мс, на эмуляторе до 5 с). С дефолтными 500 мс плеер, пересобранный при выключении
            // улучшения видео, успевал подключить декодер к ещё занятой поверхности: «already connected».
            .setReleaseTimeoutMs(if (isEmulator()) EMULATOR_RELEASE_TIMEOUT_MS else RELEASE_TIMEOUT_MS)
            .build()
        // Конвейер эффектов Media3 создаётся только если setVideoEffects вызван до prepare(): позже он
        // молча игнорируется. Поэтому GL-конвейер поднимаем сразу, но только при включённом улучшении —
        // остальным пользователям обычный вывод без лишнего GL-прохода.
        val effectsEnabled = resolvedEnhancementMode != VideoEnhancementMode.OFF
        if (effectsEnabled) exoPlayer.setVideoEffects(resolvedEnhancementMode.videoEffects())
        exoPlayer.addAnalyticsListener(PlayerDecoderAnalyticsListener(analyticsTracker))
        exoPlayer.addAnalyticsListener(PlayerQualitySignalsListener(qualitySignals))
        exoPlayer.addAnalyticsListener(
            PlayerBufferingAnalyticsListener(
                tracker = analyticsTracker,
                profile = bufferProfile,
                currentUriHost = { exoPlayer.currentMediaItem?.localConfiguration?.uri?.host },
            ),
        )
        return PlayerExoPlayerBundle(exoPlayer, trackSelector, videoEffectsReady = effectsEnabled)
    }

    /**
     * На эмуляторе аппаратный AVC-декодер (`c2.goldfish.h264.decoder`) на части образов падает уже после старта
     * (`ERROR_CODE_DECODING_FAILED`), и fallback его не обходит. Только для эмулятора (по `Build.HARDWARE`) программные
     * декодеры идут первыми; на реальных устройствах порядок остаётся системным.
     */
    private fun emulatorSoftwareFirstSelector(): MediaCodecSelector {
        if (!isEmulator()) return MediaCodecSelector.DEFAULT
        return MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            MediaCodecSelector.DEFAULT
                .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                .sortedBy { it.hardwareAccelerated }
        }
    }

    /**
     * ExoPlayer.Builder требует LoadControl, аудиофокус и эффекты синхронно до `prepare()`.
     * Читаем все нужные настройки одним параллельным блоком на `Dispatchers.IO` с общим таймаутом
     * [BUFFER_PROFILE_READ_TIMEOUT_MS] (вместо трёх последовательных `runBlocking`).
     */
    private fun readStartupSettings(includeEnhancementMode: Boolean): PlayerStartupSettings =
        runBlocking {
            withTimeoutOrNull(BUFFER_PROFILE_READ_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    val bufferProfile = async { settingsStore.playerBufferProfile.first() }
                    val audioFocusDisabled = async { settingsStore.audioFocusDisabled.first() }
                    val enhancementMode = if (includeEnhancementMode) {
                        async { settingsStore.videoEnhancementMode.first() }
                    } else {
                        null
                    }
                    PlayerStartupSettings(
                        bufferProfile = bufferProfile.await(),
                        audioFocusDisabled = audioFocusDisabled.await(),
                        enhancementMode = enhancementMode?.await() ?: VideoEnhancementMode.OFF,
                    )
                }
            }
        } ?: PlayerStartupSettings()

    private data class PlayerStartupSettings(
        val bufferProfile: PlayerBufferProfile = PlayerBufferProfile.SMALL,
        val audioFocusDisabled: Boolean = false,
        val enhancementMode: VideoEnhancementMode = VideoEnhancementMode.OFF,
    )

    private fun isEmulator(): Boolean =
        Build.HARDWARE.equals("ranchu", ignoreCase = true) || Build.HARDWARE.equals("goldfish", ignoreCase = true)

    private fun Context.isLowRamDevice(): Boolean =
        (getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true

    internal companion object {
        /** Атрибуты воспроизведения; используются и при живой смене режима аудиофокуса. */
        val MEDIA_AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        private const val BUFFER_PROFILE_READ_TIMEOUT_MS = 500L
        private const val RELEASE_TIMEOUT_MS = 2_000L
        private const val EMULATOR_RELEASE_TIMEOUT_MS = 6_000L
    }
}
