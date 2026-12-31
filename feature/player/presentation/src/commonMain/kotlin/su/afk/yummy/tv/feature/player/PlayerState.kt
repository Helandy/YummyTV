package su.afk.yummy.tv.feature.player

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.model.settings.PlayerZoomLevel
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerProgressSnapshot
import su.afk.yummy.tv.feature.player.model.PlayerResolveLogEntry
import su.afk.yummy.tv.feature.player.model.PlayerServers
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy
import su.afk.yummy.tv.feature.player.utils.isPlayerVolumeStabilizationSupported

class PlayerState {
    data class State(
        val animeTitle: String = "",
        val animeId: Int = 0,
        val posterUrl: String = "",
        /** Обложка медиа-уведомления/медиа-сессии; считает VM через PlayerArtworkHandler. */
        val artworkUrl: String? = null,
        val sourceGraph: PlayerSourceGraph = PlayerSourceGraph(),
        val sourceSelection: PlayerSourceSelection = PlayerSourceSelection(),
        val dubbingResumeMs: Long = -1L,
        val retryKey: Int = 0,
        val streamUrl: String? = null,
        val streamHeaders: Map<String, String> = emptyMap(),
        val streamQualityMap: LinkedHashMap<String, String>? = null,
        val servers: PlayerServers? = null,
        val selectedQuality: String? = null,
        /** Адаптивное качество включено в настройках (общее с экраном настроек). */
        val adaptiveQualityEnabled: Boolean = true,
        /** Потолок высоты для адаптивного режима: выбранное в настройках качество, «Лучшее» — без лимита. */
        val adaptiveCeilingHeight: Int = QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT,
        /** Серия, в которой пользователь выбрал качество вручную: адаптация в ней не вмешивается. */
        val manualQualityEpisode: String? = null,
        /**
         * Серия, в которой после ошибки воспроизведения уже сделан автоматический шаг на качество ниже.
         * Не даёт зациклиться; сбрасывается, когда поток снова заиграл.
         */
        val qualityFallbackEpisode: String? = null,
        /**
         * Резервный узел CDN для текущего потока: подпись от узла не зависит, поэтому при отказе
         * узла хост подменяется на месте, без перерезолва источника.
         */
        val streamFailoverHost: String? = null,
        /** Название играющего источника (раздача торрента) для чипа в плеере; null — чип показывает озвучку. */
        val streamSourceLabel: String? = null,
        val allohaAudioTracks: List<AllohaAudioTrack> = emptyList(),
        val selectedAllohaAudioId: String? = null,
        val allohaSubtitles: List<AllohaSubtitleTrack> = emptyList(),
        /** Index into [allohaSubtitles]; null means subtitles are off. */
        val selectedAllohaSubtitleIndex: Int? = null,
        /** Подключённая внешняя дорожка субтитров (OpenSubtitles); имеет приоритет над встроенными/Alloha. */
        val activeExternalSubtitle: ExternalSubtitleTrack? = null,
        /** Сдвиг тайминга субтитров в миллисекундах (шаг ±500 мс, 0 — без сдвига). */
        val subtitleSyncOffsetMs: Long = 0L,
        /** Доступен ли поиск субтитров в OpenSubtitles (подключён ли `:external:opensubtitles`). */
        val openSubtitlesAvailable: Boolean = true,
        /** Состояние поиска субтитров в OpenSubtitles. */
        val openSubtitles: OpenSubtitlesUiState = OpenSubtitlesUiState(),
        val selectedSpeed: Float = 1f,
        val resizeMode: PlayerResizeMode = PlayerResizeMode.FIT,
        val zoomLevel: PlayerZoomLevel = PlayerZoomLevel.PERCENT_10,
        val subtitleStyle: PlayerSubtitleStyleSettings = PlayerSubtitleStyleSettings(),
        val playerError: String? = null,
        /**
         * Текст [playerError], если он вызван ошибкой декодера устройства (подсказываем сменить качество).
         * Сравнивается со [playerError], поэтому сам сбрасывать не нужно: другая ошибка — другой текст.
         */
        val decoderErrorMessage: String? = null,
        /** Текущий шаг получения потока; null, пока резолв не идёт. */
        val resolveStatus: PlayerStreamResolveStatus? = null,
        /** Журнал шагов и сетевых запросов текущего резолва. */
        val resolveLog: ImmutableList<PlayerResolveLogEntry> = persistentListOf(),
        /** Лог шагов под спиннером — только при включённой «Записи логов»; иначе один текущий шаг. */
        val showResolveLog: Boolean = false,
        /** Оверлей с информацией о видео поверх плеера — при включённой «Записи логов» и отдельном тогле. */
        val showVideoDiagnostics: Boolean = false,
        val kodikBlockedError: String? = null,
        val resumeFromMs: Long = 0L,
        val playbackPositionMs: Long = 0L,
        val playbackDurationMs: Long = 0L,
        val autoSkipOpeningsEndings: Boolean = false,
        val autoSkipDelaySeconds: Int = 5,
        val showOpeningOnTimeline: Boolean = false,
        val autoPlayNextEpisode: Boolean = false,
        val nextEpisodeSwitchDelaySeconds: Int = 10,
        /** Через сколько секунд бездействия скрываются контролы. */
        val controlsAutoHideSeconds: Int = 4,
        val pictureInPictureEnabled: Boolean = true,
        /** Разблокировка экрана в мобильном плеере требует удержания кнопки. */
        val holdToConfirmEnabled: Boolean = true,
        val playerOrientationMode: PlayerOrientationMode = PlayerOrientationMode.SYSTEM,
        val mobileGestureTutorialReady: Boolean = false,
        val showMobileGestureTutorial: Boolean = false,
        val tvControlsTutorialReady: Boolean = false,
        val showTvControlsTutorial: Boolean = false,
        val tvPlayerVolumeKeysEnabled: Boolean = false,
        val advancedPlayerVolumeEnabled: Boolean = false,
        val volumeStabilizationEnabled: Boolean = false,
        /** Улучшение картинки: выключено, резкость или апскейл. */
        val videoEnhancementMode: VideoEnhancementMode = VideoEnhancementMode.OFF,
        /** Автоматически отключать улучшение картинки на видео выше 1080p (1440p, 4K). */
        val disableVideoEnhancementOn1080p: Boolean = true,
        /** Пользователь принимает дроп кадров: улучшение картинки автоматически не отключаем. */
        val keepVideoEnhancementOnFrameDrops: Boolean = false,
        /** DynamicsProcessing есть только с API 28 — ниже тумблер стабилизации не показываем. */
        val volumeStabilizationSupported: Boolean = isPlayerVolumeStabilizationSupported,
        val mobileVideoScale: Float = 1f,
        val mobileVideoOffsetX: Float = 0f,
        val mobileVideoOffsetY: Float = 0f,
        val isOfflinePlayback: Boolean = false,
        /** Локальный прогресс серий тайтла: подписи просмотра в списке серий. */
        val watchProgress: List<AnimeWatchProgress> = emptyList(),
        /** Пометки серий (филлер/рекап) из MyAnimeList по `episodeGroupKey()`; пусто, если пометки выключены в настройках. */
        val episodeFlags: Map<String, EpisodeFlags> = emptyMap(),
        val isLocalFile: Boolean = false,
        val offlineCacheKey: String? = null,
        /** `VideoDownloadCacheKeyScheme.storageValue` скачанной серии; 0 — старая схема ключей. */
        val offlineCacheKeyScheme: Int = 0,
        val isPlaybackRecovering: Boolean = false,
        val showChangePlayerHint: Boolean = false,
        val finalEpisodeAction: PlayerFinalEpisodeAction = PlayerFinalEpisodeAction.Loading,
        /** Озвучки с звездой (ключи `dubbingStarKey`): в списке выбора идут первыми. */
        val starredDubbings: Set<String> = emptySet(),
        /** Балансеры с звездой (ключи `balancerStarKey`): в списке выбора идут первыми. */
        val starredBalancers: Set<String> = emptySet(),
    ) : UiState {
        /**
         * Воспроизведение ждёт туториал ТВ-управления: пока настройка не прочитана (иначе видео
         * успело бы стартовать под ним) и пока он показан. После закрытия видео стартует само.
         */
        val tvTutorialBlocksPlayback: Boolean
            get() = !tvControlsTutorialReady || showTvControlsTutorial

        /** То же для туториала жестов мобильного плеера. */
        val mobileTutorialBlocksPlayback: Boolean
            get() = !mobileGestureTutorialReady || showMobileGestureTutorial
    }

    /** Пользовательские действия и события воспроизведения на экране плеера. */
    sealed interface Event : UiEvent {
        /** Экран плеера переиспользуется для нового пункта назначения (навигация без пересоздания VM). */
        data class NavigateToDestination(val destination: PlayerDestination) : Event

        /** Пользователь нажал кнопку возврата. */
        data object Back : Event

        /** Пользователь открыл экран деталей текущего тайтла. */
        data object OpenDetails : Event

        /** Пользователь выбрал предыдущий эпизод. */
        data object PrevEpisode : Event

        /**
         * Пользователь выбрал серию из ленты серий по номеру. Если серии нет в активном балансере,
         * плеер переключается на балансер, где она есть.
         */
        data class EpisodeSelected(val number: String) : Event

        /** Пользователь выбрал следующий эпизод из указанного источника. */
        data class NextEpisode(val source: PlayerNextEpisodeSource = PlayerNextEpisodeSource.Controls) : Event

        /** В диалоге «серии нет» выбран источник, где следующая серия есть. */
        data class NextEpisodeSourceSelected(val selection: PlayerSourceSelection) : Event

        /** Воспроизведение эпизода дошло до завершения с текущей позицией и длительностью. */
        data class EpisodeCompleted(
            val positionMs: Long,
            val durationMs: Long,
            val episodeUrl: String = "",
        ) : Event

        /**
         * Пользователь выбрал озвучку по индексу в `PlayerPlaybackUiState.dubbingNames`, сохранив
         * текущую позицию.
         */
        data class DubbingSelected(
            val index: Int,
            val currentPosMs: Long,
        ) : Event

        /**
         * Пользователь выбрал балансер по индексу в `PlayerPlaybackUiState.balancerNames` (не по
         * индексу графа — перевод делает ViewModel), сохранив текущую позицию.
         */
        data class BalancerSelected(
            val index: Int,
            val currentPosMs: Long,
        ) : Event

        data class ServerSelected(
            val server: String,
            val currentPosMs: Long,
        ) : Event

        /**
         * Выбрано качество потока с сохранением текущей позиции. [auto] — переключение адаптивным
         * режимом, а не пользователем: ручной выбор отключает адаптацию для серии.
         */
        data class QualitySelected(
            val quality: String,
            val currentPosMs: Long,
            val auto: Boolean = false,
        ) : Event

        /**
         * Пользователь выбрал качество на экране ошибки декодера: поток перезапрашивается в этом
         * качестве с позиции [currentPosMs].
         */
        data class ChangeQualityAfterError(
            val quality: String,
            val currentPosMs: Long,
        ) : Event

        /**
         * Пользователь выбрал озвучку из собственного списка Alloha (шестерёнка её плеера) —
         * переключение потока внутри той же сессии, как смена качества.
         */
        data class AllohaAudioTrackSelected(
            val audioId: String,
            val currentPosMs: Long,
        ) : Event

        /** Пользователь выбрал субтитры Alloha (индекс в списке) или выключил их (null). */
        data class AllohaSubtitleSelected(
            val index: Int?,
            val currentPosMs: Long,
        ) : Event

        /** Пользователь изменил стиль субтитров в боковой панели плеера. */
        data class SubtitleStyleChanged(val settings: PlayerSubtitleStyleSettings) : Event

        /**
         * Пользователь включил или выключил адаптивное качество в боковой панели плеера; настройка
         * общая. Включение возвращает адаптацию и в серии, где качество выбрали вручную.
         */
        data class AdaptiveQualityToggled(val enabled: Boolean) : Event

        /**
         * Пользователь сдвинул ползунок качества при включённой адаптивности: это новый лимит
         * (общий с «Предпочитаемым качеством»), адаптация остаётся включённой.
         */
        data class AdaptiveQualityLimitSelected(
            val quality: String,
            val currentPosMs: Long,
        ) : Event

        /** Пользователь выбрал в ползунке лимита пункт «Лучшее»: потолка нет, в настройки пишется «Лучшее». */
        data object AdaptiveQualityLimitBestSelected : Event

        /** Пользователь включил или выключил стабилизацию громкости в боковой панели плеера. */
        data class VolumeStabilizationToggled(val enabled: Boolean) : Event

        /** Пользователь выбрал режим улучшения видео в панели плеера. */
        data class VideoEnhancementModeSelected(val mode: VideoEnhancementMode) : Event

        /** При включённом улучшении видео устройство массово пропускает кадры: картинка отстаёт от звука. */
        data object VideoEnhancementOverloaded : Event

        /**
         * Выбранный поток выходит за возможности декодера устройства (например, AV1 1080p без аппаратного
         * декодера), но первый кадр всё же показан: воспроизведение может тормозить и рассыпаться на артефакты.
         */
        data object DecoderMayStruggle : Event

        /** Пользователь выбрал скорость воспроизведения. */
        data class SpeedSelected(val speed: Float) : Event

        /** Пользователь выбрал режим изменения размера видео. */
        data class ResizeModeSelected(val mode: PlayerResizeMode) : Event

        /** Пользователь выбрал ориентацию экрана плеера прямо из плеера. */
        data class OrientationModeSelected(val mode: PlayerOrientationMode) : Event

        /** Пользователь выбрал уровень масштабирования видео. */
        data class ZoomLevelSelected(val level: PlayerZoomLevel) : Event

        /** Пользователь изменил масштаб и смещение видео на мобильном экране. */
        data class MobileVideoTransformChanged(
            val scale: Float,
            val offsetX: Float,
            val offsetY: Float,
        ) : Event

        /** Плеер сообщил текущую позицию, длительность и адрес эпизода. */
        data class PlaybackPositionChanged(
            val positionMs: Long,
            val durationMs: Long,
            val episodeUrl: String = "",
            /** Позиция получена во время реального воспроизведения, а не при seek/паузе. */
            val isPlayed: Boolean = false,
        ) : Event

        /** Плеер запросил сохранение снимка прогресса просмотра. */
        data class SaveProgress(
            val snapshot: PlayerProgressSnapshot,
            /** Отправить на сервер сразу, минуя интервал плановой синхронизации (пауза, уход в фон). */
            val forceRemoteSync: Boolean = false,
            /** Уход из приложения (ON_PAUSE): отправка через очередь мутаций, переживает смерть процесса. */
            val leaving: Boolean = false,
        ) : Event

        /** Пользователь выбрал пропуск сегмента указанного типа и диапазона. */
        data class SkipSegmentSelected(
            val type: PlayerSkipType,
            val fromMs: Long,
            val toMs: Long,
        ) : Event

        /** Плеер сообщил об ошибке воспроизведения с техническими деталями. */
        data class PlaybackError(
            val message: String,
            val errorCode: String? = null,
            val errorType: String? = null,
            val positionMs: Long = 0L,
            /** Сжатая цепочка причин (без обфусцированных имён классов) для аналитики. */
            val cause: String? = null,
            /** HTTP-код нестандартного ответа CDN, если ошибка пришла от HTTP-источника. */
            val httpStatusCode: Int? = null,
            /** Маркер отказа CDN из заголовка `X-VD` (`session_blocked`, `client_blocked`, …). */
            val xVd: String? = null,
            /** Исходное исключение Media3 для сохранения стектрейса и `Caused by:` в репортах. */
            val throwable: Throwable? = null,
        ) : Event

        /**
         * Источник упал на самом конце потока (битый последний сегмент): серию досмотрели, это конец
         * эпизода, а не ошибка. Конец эпизода UI отрабатывает сам, событие нужно для сброса ретраев и аналитики.
         */
        data class PlaybackEndedWithError(
            val message: String,
            val errorCode: String? = null,
            val cause: String? = null,
            val positionMs: Long = 0L,
            val durationMs: Long = 0L,
        ) : Event

        /** Новый media item подготовлен после фонового восстановления воспроизведения. */
        data object PlaybackReady : Event

        /** Плеер слишком долго буферизуется при запрошенном воспроизведении. */
        data class PlaybackStalled(val hasCdnMirrors: Boolean) : Event

        /** Пользователь завершил одноразовое обучение жестам мобильного плеера. */
        data object MobileGestureTutorialDismissed : Event

        /** Пользователь завершил одноразовое обучение управлению ТВ-плеером. */
        data object TvControlsTutorialDismissed : Event

        /** Пользователь запросил повторное получение потока. */
        data object RetryStream : Event

        /** TV-приложение ушло в фон с открытым экраном плеера. */
        data object TvAppBackgrounded : Event

        /** Пользователь перешёл к оценке текущего тайтла. */
        data object RateTitle : Event

        /** Пользователь перешёл к управлению уведомлениями о новых сериях. */
        data object ManageSubscriptions : Event

        /** Пользователь открыл страницу поиска субтитров OpenSubtitles. */
        data object OpenSubtitlesSheetOpened : Event

        /** Пользователь изменил язык поиска OpenSubtitles (например, `ru`, `en`, `ru,en`). */
        data class OpenSubtitlesLanguageChanged(val language: String) : Event

        /** Пользователь изменил строку поиска (название или IMDb id `tt...`). */
        data class OpenSubtitlesQueryChanged(val query: String) : Event

        /** Пользователь изменил номер сезона для поиска OpenSubtitles. */
        data class OpenSubtitlesSeasonChanged(val season: Int) : Event

        /** Пользователь изменил номер серии для поиска OpenSubtitles. */
        data class OpenSubtitlesEpisodeChanged(val episode: Int) : Event

        /** Пользователь переключил тип контента (Сериал / Фильм) для поиска OpenSubtitles. */
        data class OpenSubtitlesMediaTypeChanged(val mediaType: OpenSubtitlesMediaType) : Event

        /** Пользователь выбрал конкретный тайтл из найденных кандидатов Cinemeta. */
        data class OpenSubtitlesCandidateSelected(val candidate: OpenSubtitlesCandidateTitle) : Event

        /** Пользователь подтвердил ручной поиск субтитров. */
        data object OpenSubtitlesSearchSubmitted : Event

        /** Пользователь выбрал дорожку OpenSubtitles — скачать и подключить к плееру. */
        data class OpenSubtitlesTrackSelected(
            val item: OpenSubtitlesItem,
            val currentPosMs: Long,
        ) : Event

        /** Пользователь выключил внешние субтитры или переключился на встроенную дорожку. */
        data class ExternalSubtitleCleared(val currentPosMs: Long) : Event

        /** Пользователь изменил сдвиг тайминга субтитров в мс. */
        data class SubtitleSyncOffsetChanged(val offsetMs: Long) : Event
    }

    sealed interface Effect : UiEffect {
        /** Короткое сообщение поверх плеера, например о смене озвучки или балансера. */
        data class ShowToast(
            val message: String,
            val long: Boolean = false,
        ) : Effect

        /** Кнопка «следующая серия», а в активной озвучке её нет — объяснить и предложить другой источник. */
        data class ShowNextEpisodeUnavailable(val info: PlayerNextEpisodeUnavailable) : Effect
    }
}
