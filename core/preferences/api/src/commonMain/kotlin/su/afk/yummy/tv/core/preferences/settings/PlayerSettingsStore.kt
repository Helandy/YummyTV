package su.afk.yummy.tv.core.preferences.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerMobileVideoTransformSettings
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.PlayerResizeSettings
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.model.settings.PlayerZoomLevel
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.model.settings.WatchedThresholds

/** Поведение и настройки плеера: воспроизведение, жесты, громкость, размер кадра. */
interface PlayerSettingsStore {

    val preferredVideoQuality: Flow<PreferredVideoQuality>

    /** Включено ли адаптивное качество видео. */
    val adaptiveVideoQualityEnabled: Flow<Boolean>
    val autoSkipOpeningsEndings: Flow<Boolean>

    /** Задержка перед автопропуском опенинга/эндинга, сек (1..15). */
    val autoSkipDelaySeconds: Flow<Int>

    val lastMovyServer: Flow<String?>
    suspend fun setLastMovyServer(server: String)

    /** Показывать участок опенинга на полосе прогресса плеера. */
    val showOpeningOnTimeline: Flow<Boolean>
    val autoPlayNextEpisode: Flow<Boolean>

    /** Задержка перед авто-переключением на следующую серию, сек. 0 = мгновенно. */
    val nextEpisodeSwitchDelaySeconds: Flow<Int>

    /** Через сколько секунд бездействия скрываются контролы плеера (1–10). */
    val playerControlsAutoHideSeconds: Flow<Int>

    val pictureInPictureEnabled: Flow<Boolean>

    /** Разблокировка экрана в мобильном плеере срабатывает только по удержанию (по умолчанию да). */
    val holdToConfirmEnabled: Flow<Boolean>

    /** Принудительная альбомная ориентация плеера, не зависящая от системной блокировки поворота. */
    val playerOrientationMode: Flow<PlayerOrientationMode>
    val suggestNextEpisodeOnWatched: Flow<Boolean>

    /** Автоматически переносить тайтл в «Смотрю» / «Просмотрено» по прогрессу просмотра. */
    val autoManageLibraryLists: Flow<Boolean>

    /** Сколько минут до конца серии может остаться, чтобы она считалась просмотренной. */
    val watchedThresholds: Flow<WatchedThresholds>
    val mobilePlayerGestureTutorialDismissed: Flow<Boolean>
    val tvPlayerControlsTutorialDismissed: Flow<Boolean>
    val tvPlayerVolumeKeysEnabled: Flow<Boolean>
    val advancedPlayerVolumeEnabled: Flow<Boolean>
    val advancedPlayerVolumePercent: Flow<Int>

    /** Яркость мобильного плеера в процентах; `null` — пользователь её не менял, действует системная. */
    val mobilePlayerBrightnessPercent: Flow<Int?>

    /** Скорость воспроизведения, выбранная в плеере последней; общая для всех тайтлов. */
    val playerPlaybackSpeed: Flow<Float>

    /** Стабилизация громкости (сжатие динамического диапазона аудио). */
    val volumeStabilizationEnabled: Flow<Boolean>

    /** Улучшение картинки в плеере: выключено, резкость или апскейл. */
    val videoEnhancementMode: Flow<VideoEnhancementMode>

    /** Автоматически отключать улучшение картинки на видео выше 1080p (1440p, 4K). */
    val disableVideoEnhancementOn1080p: Flow<Boolean>

    /** Не отключать улучшение картинки автоматически при дропе кадров. */
    val keepVideoEnhancementOnFrameDrops: Flow<Boolean>

    /** Аудиофокус плеера отключён пользователем (плеер не реагирует на перехват фокуса другими приложениями). */
    val audioFocusDisabled: Flow<Boolean>

    /** Размер оперативного буфера ExoPlayer: запас видео впереди позиции и лимит памяти под него. */
    val playerBufferProfile: Flow<PlayerBufferProfile>

    /** User-Agent запросов к балансерам и их CDN (кроме Alloha); только из проверенного списка. */
    val browserUserAgentProfile: Flow<BrowserUserAgentProfile>
    val playerResizeMode: Flow<PlayerResizeMode>
    val playerZoomLevel: Flow<PlayerZoomLevel>

    /** Оформление субтитров: размер, цвет, фон, смещение по вертикали. */
    val playerSubtitleStyle: Flow<PlayerSubtitleStyleSettings>

    /** Предпочитаемый язык поиска субтитров в OpenSubtitles (по умолчанию `ru`). */
    val openSubtitlesLanguage: Flow<String>
        get() = flowOf(DEFAULT_OPEN_SUBTITLES_LANGUAGE)

    /** Отображать оверлей с информацией о видео поверх плеера (работает при включённой записи логов). */
    val playerDiagnosticsOverlayEnabled: Flow<Boolean>

    /** Озвучка, в которой тайтл смотрели в источнике 4K; `null`, если не запоминали. */
    fun anime4kDubbing(animeId: Int): Flow<String?>

    fun playerResizeSettings(
        animeId: Int,
        animeTitle: String,
        playerName: String,
    ): Flow<PlayerResizeSettings>

    fun playerMobileVideoTransformSettings(
        animeId: Int,
        animeTitle: String,
        playerName: String,
    ): Flow<PlayerMobileVideoTransformSettings>

    suspend fun setPreferredVideoQuality(quality: PreferredVideoQuality)

    /** Адаптивное качество: плеер сам понижает и повышает качество; предпочитаемое тогда не нужно. */
    suspend fun setAdaptiveVideoQualityEnabled(enabled: Boolean)
    suspend fun setDisableVideoEnhancementOn1080p(enabled: Boolean)
    suspend fun setKeepVideoEnhancementOnFrameDrops(enabled: Boolean)
    suspend fun setAutoSkipOpeningsEndings(enabled: Boolean)
    suspend fun setAutoSkipDelaySeconds(seconds: Int)
    suspend fun setShowOpeningOnTimeline(enabled: Boolean)
    suspend fun setAutoPlayNextEpisode(enabled: Boolean)
    suspend fun setNextEpisodeSwitchDelaySeconds(seconds: Int)
    suspend fun setPlayerControlsAutoHideSeconds(seconds: Int)
    suspend fun setPictureInPictureEnabled(enabled: Boolean)
    suspend fun setHoldToConfirmEnabled(enabled: Boolean)
    suspend fun setPlayerOrientationMode(mode: PlayerOrientationMode)
    suspend fun setSuggestNextEpisodeOnWatched(enabled: Boolean)
    suspend fun setAutoManageLibraryLists(enabled: Boolean)
    suspend fun setWatchedThresholds(thresholds: WatchedThresholds)
    suspend fun dismissMobilePlayerGestureTutorial()
    suspend fun resetMobilePlayerGestureTutorial()
    suspend fun dismissTvPlayerControlsTutorial()
    suspend fun resetTvPlayerControlsTutorial()
    suspend fun setTvPlayerVolumeKeysEnabled(enabled: Boolean)
    suspend fun setAdvancedPlayerVolumeEnabled(enabled: Boolean)
    suspend fun setAdvancedPlayerVolumePercent(percent: Int)
    suspend fun setMobilePlayerBrightnessPercent(percent: Int)

    /** Сбрасывает ручную яркость плеера: дальше действует системная (авто). */
    suspend fun clearMobilePlayerBrightness()
    suspend fun setPlayerPlaybackSpeed(speed: Float)
    suspend fun setVolumeStabilizationEnabled(enabled: Boolean)
    suspend fun setVideoEnhancementMode(mode: VideoEnhancementMode)
    suspend fun setAudioFocusDisabled(disabled: Boolean)
    suspend fun setPlayerBufferProfile(profile: PlayerBufferProfile)
    suspend fun setBrowserUserAgentProfile(profile: BrowserUserAgentProfile)
    suspend fun setPlayerResizeMode(mode: PlayerResizeMode)
    suspend fun setPlayerZoomLevel(level: PlayerZoomLevel)
    suspend fun setPlayerSubtitleStyle(settings: PlayerSubtitleStyleSettings)
    suspend fun setOpenSubtitlesLanguage(language: String) {}
    suspend fun setPlayerDiagnosticsOverlayEnabled(enabled: Boolean)

    suspend fun setAnime4kDubbing(
        animeId: Int,
        dubbing: String,
    )

    suspend fun setPlayerResizeSettings(
        animeId: Int,
        animeTitle: String,
        playerName: String,
        settings: PlayerResizeSettings,
    )

    suspend fun setPlayerMobileVideoTransformSettings(
        animeId: Int,
        animeTitle: String,
        playerName: String,
        settings: PlayerMobileVideoTransformSettings,
    )

    companion object {
        const val DEFAULT_OPEN_SUBTITLES_LANGUAGE = "ru"
    }
}
