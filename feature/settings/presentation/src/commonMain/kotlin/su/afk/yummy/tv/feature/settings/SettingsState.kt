package su.afk.yummy.tv.feature.settings

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.DetailsSectionConfig
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.HomeBlockConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.core.model.settings.YaniApiQuota
import su.afk.yummy.tv.core.model.settings.YaniApplicationToken
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.utils.system.CacheStorageEntry
import su.afk.yummy.tv.feature.settings.model.DetailsButtonMoveDirection
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.model.TorrServerCheckStatus
import su.afk.yummy.tv.feature.settings.model.UpdateCheckStatus
import su.afk.yummy.tv.feature.settings.model.YaniDevAppsSectionState
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory

class SettingsState {
    @Immutable
    data class State(
        val interfaceMode: AppInterfaceMode = AppInterfaceMode.MOBILE,
        val appTheme: AppTheme = AppTheme.WARM_AMBER,
        val backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
        val navTransitionStyle: NavTransitionStyle = NavTransitionStyle.FADE_SCALE,
        val mobileNavigationBarStyle: MobileNavigationBarStyle = MobileNavigationBarStyle.STANDARD,
        val posterCardSize: PosterCardSize = PosterCardSize.STANDARD,
        val titleCardLayout: TitleCardLayout = TitleCardLayout.TILE,
        val showCatalogTitleYear: Boolean = false,
        val showEpisodeFlags: Boolean = true,
        val minimalDetails: Boolean = false,
        val newEpisodesSectionEnabled: Boolean = true,
        val seasonalDecorationsEnabled: Boolean = true,
        val seasonalThemeOverride: SeasonalTheme? = null,
        val seasonalTheme: SeasonalTheme = SeasonalTheme.NONE,
        val newEpisodesSources: Set<NewEpisodesSource> = NewEpisodesSource.DEFAULT,
        val showLibraryTitleYear: Boolean = false,
        val libraryContinueWatchingCardSize: LibraryContinueWatchingCardSize =
            LibraryContinueWatchingCardSize.LARGE,
        val preferredVideoQuality: PreferredVideoQuality = PreferredVideoQuality.BEST,
        val adaptiveVideoQualityEnabled: Boolean = false,
        val isPreviewChannelBrowsable: Boolean = false,
        val tvViewerPickerOnStart: Boolean = false,
        val watchNextEnabled: Boolean = true,
        val autoSkipOpeningsEndings: Boolean = false,
        val autoSkipDelaySeconds: Int = 5,
        val showOpeningOnTimeline: Boolean = false,
        val autoPlayNextEpisode: Boolean = false,
        val nextEpisodeSwitchDelaySeconds: Int = 10,
        val playerControlsAutoHideSeconds: Int = 4,
        val pictureInPictureEnabled: Boolean = true,
        val holdToConfirmEnabled: Boolean = true,
        val playerOrientationMode: PlayerOrientationMode = PlayerOrientationMode.SYSTEM,
        val subtitleStyle: PlayerSubtitleStyleSettings = PlayerSubtitleStyleSettings(),
        val mobilePlayerGestureTutorialDismissed: Boolean = false,
        val tvPlayerControlsTutorialDismissed: Boolean = false,
        /** Онбординг уже пройден хотя бы частично, поэтому его можно показать заново. */
        val onboardingResetAvailable: Boolean = false,
        val suggestNextEpisodeOnWatched: Boolean = true,
        val autoManageLibraryLists: Boolean = true,
        /** Пуши о новых сериях не выключены пользователем (системное разрешение — отдельно). */
        val episodePushEnabled: Boolean = true,
        /** Локальный пуш о новых сериях из списков не выключен пользователем. */
        val libraryEpisodePushEnabled: Boolean = true,
        /** Системный запрос разрешения на уведомления уже показывали. */
        val notificationPermissionRequested: Boolean = false,
        val watchedThresholds: WatchedThresholds = WatchedThresholds(),
        val tvPlayerVolumeKeysEnabled: Boolean = false,
        val advancedPlayerVolumeEnabled: Boolean = false,
        val volumeStabilizationEnabled: Boolean = false,
        /** Улучшение картинки в плеере: выключено, резкость или апскейл. */
        val videoEnhancementMode: VideoEnhancementMode = VideoEnhancementMode.OFF,
        val disableVideoEnhancementOn1080p: Boolean = true,
        val keepVideoEnhancementOnFrameDrops: Boolean = false,
        /** Аудиофокус плеера отключён пользователем. */
        val audioFocusDisabled: Boolean = false,
        val playerBufferProfile: PlayerBufferProfile = PlayerBufferProfile.SMALL,
        val browserUserAgentProfile: BrowserUserAgentProfile = BrowserUserAgentProfile.DEFAULT,
        /** Сжатие динамического диапазона (DynamicsProcessing) доступно только с Android 9 (API 28). */
        val volumeStabilizationSupported: Boolean = false,
        val videoExportAutoEnabled: Boolean = false,
        val videoDownloadWifiOnly: Boolean = false,
        val yaniApplicationToken: String = "",
        val yaniApiQuota: YaniApiQuota? = null,
        val isYaniSignedIn: Boolean = false,
        val isCreatingYaniAppToken: Boolean = false,
        val yaniAppTokenCreationError: String? = null,
        val yaniDevApps: YaniDevAppsSectionState = YaniDevAppsSectionState(),
        /** Показывать вход и создание ключа доступа (Passkey) в мобильном аккаунте; по умолчанию выключено. */
        val yaniPasskeyAuthVisible: Boolean = false,
        val contentLanguage: YaniContentLanguage = YaniContentLanguage.DEFAULT,
        val interfaceLanguage: AppInterfaceLanguage = AppInterfaceLanguage.DEFAULT,
        val libraryTabOrder: ImmutableList<LibraryTabKind> =
            SettingsStore.defaultLibraryTabOrder.toImmutableList(),
        val homeBlocks: ImmutableList<HomeBlockConfig> = HomeBlockConfig.default.toImmutableList(),
        val detailsSections: ImmutableList<DetailsSectionConfig> = DetailsSectionConfig.default.toImmutableList(),
        val videoExportDirectoryName: String? = null,
        val cacheStorageEntries: ImmutableList<CacheStorageEntry> = persistentListOf(),
        val cacheStorageTotalBytes: Long = 0L,
        val isCacheStorageLoading: Boolean = false,
        val isCacheClearing: Boolean = false,
        val isGuestDataClearConfirmVisible: Boolean = false,
        val isGuestDataClearing: Boolean = false,
        val saveLastSearchEnabled: Boolean = false,
        val updateCheck: UpdateCheckStatus = UpdateCheckStatus.Idle,
        val betaUpdatesEnabled: Boolean = false,
        /** Настройки торрент-источника (TorrServer + индексатор). */
        val torrent: TorrentSettings = TorrentSettings(),
        /** Подключён модуль торрентов, способный проверить связь с TorrServer (иначе кнопки проверки нет). */
        val torrServerCheckAvailable: Boolean = false,
        val torrServerCheck: TorrServerCheckStatus = TorrServerCheckStatus.Idle,
        /** Запись логов приложения в файл включена; пока выключена — «Поделиться логами» скрыто. */
        val appLogRecordingEnabled: Boolean = false,
        /** Показывать оверлей с информацией о видео поверх плеера (видим при включённой записи логов). */
        val playerDiagnosticsOverlayEnabled: Boolean = false,
        /** Показан диалог: запись логов включится только после холодного перезапуска приложения. */
        val isLogRecordingRestartConfirmVisible: Boolean = false,
        /** Токен сессии хранится без AndroidKeyStore — прошивка не даёт им пользоваться. */
        val isFallbackSessionStorage: Boolean = false,
        /** ID устройства в аналитике, разбитый на группы по 3 цифры; null — ID недоступен. */
        val analyticsDeviceId: String? = null,
        val releaseNotes: ReleaseNotesStatus = ReleaseNotesStatus.Idle,
    ) : UiState {
        /** Задан свой токен, а не встроенный: только тогда есть что сбрасывать. */
        val isYaniApplicationTokenCustom: Boolean
            get() = yaniApplicationToken.isNotBlank() && yaniApplicationToken != YaniApplicationToken.DEFAULT
    }

    /** Пользовательские действия на экране настроек. */
    sealed interface Event : UiEvent {
        /** Пользователь нажал кнопку возврата. */
        data object BackSelected : Event

        /** Пользователь выбрал тему приложения. */
        data class AppThemeSelected(val theme: AppTheme) : Event

        /** Пользователь выбрал цвет фона интерфейса. */
        data class BackgroundStyleSelected(val style: BackgroundStyle) : Event
        data class NavTransitionStyleSelected(val style: NavTransitionStyle) : Event

        /** Оформление нижней панели мобильного интерфейса. */
        data class MobileNavigationBarStyleSelected(val style: MobileNavigationBarStyle) : Event

        /** Пользователь подтвердил смену типа интерфейса. */
        data class InterfaceModeSelected(val mode: AppInterfaceMode) : Event

        /** Пользователь выбрал размер карточек постеров. */
        data class PosterCardSizeSelected(val size: PosterCardSize) : Event

        /** Пользователь выбрал раскладку карточек тайтлов в каталоге и коллекции. */
        data class TitleCardLayoutSelected(val layout: TitleCardLayout) : Event

        /** Пользователь переключил отображение года у тайтлов в топе. */
        data object ShowCatalogTitleYearToggled : Event

        /** Пользователь переключил пометки «филлер» и «рекап» у серий. */
        data object ShowEpisodeFlagsToggled : Event

        /** Пользователь переключил минималистичный вид деталки на ТВ. */
        data object MinimalDetailsToggled : Event

        /** Пользователь включил или выключил праздничное оформление. */
        data object SeasonalDecorationsToggled : Event
        data class SeasonalThemeSelected(val theme: SeasonalTheme?) : Event

        /** Пользователь включил или выключил блок новых серий на главной. */
        data object NewEpisodesSectionToggled : Event

        /** Пользователь добавил или убрал список из тех, по которым ищутся новые серии. */
        data class NewEpisodesSourceToggled(val source: NewEpisodesSource) : Event

        /** Пользователь переключил отображение года у тайтлов в библиотеке. */
        data object ShowLibraryTitleYearToggled : Event

        /** Пользователь выбрал размер карточек продолжения просмотра в библиотеке. */
        data class LibraryContinueWatchingCardSizeSelected(
            val size: LibraryContinueWatchingCardSize,
        ) : Event

        /** Пользователь выбрал предпочитаемое качество видео. */
        data class PreferredVideoQualitySelected(val quality: PreferredVideoQuality) : Event

        data object AdaptiveVideoQualityToggled : Event

        /** Автоматически отключать улучшение видео для разрешений выше 1080p. */
        data object DisableVideoEnhancementOn1080pToggled : Event

        /** Улучшение видео не отключается автоматически при дропе кадров. */
        data object KeepVideoEnhancementOnFrameDropsToggled : Event

        /** Пользователь выбрал размер буфера плеера. */
        data class PlayerBufferProfileSelected(val profile: PlayerBufferProfile) : Event

        /** Пользователь выбрал User-Agent запросов к балансерам. */
        data class BrowserUserAgentProfileSelected(val profile: BrowserUserAgentProfile) : Event

        /** Пользователь запросил доступность preview-канала на TV. */
        data object RequestPreviewChannelBrowsable : Event

        /** Пользователь переключил публикацию в Watch Next. */
        data object TvViewerPickerOnStartToggled : Event
        data object WatchNextToggled : Event

        /** Пользователь переключил автопропуск опенингов и эндингов. */
        data object AutoSkipOpeningsEndingsToggled : Event

        /** Пользователь изменил задержку перед автопропуском опенинга/эндинга. */
        data class AutoSkipDelayChanged(val seconds: Int) : Event

        /** Пользователь переключил отображение опенинга на полосе прогресса плеера. */
        data object ShowOpeningOnTimelineToggled : Event

        /** Пользователь переключил автовоспроизведение следующей серии. */
        data object AutoPlayNextEpisodeToggled : Event

        /** Пользователь изменил задержку перед авто-переключением на следующую серию. */
        data class NextEpisodeSwitchDelayChanged(val seconds: Int) : Event

        /** Пользователь изменил время, через которое скрываются контролы плеера. */
        data class PlayerControlsAutoHideChanged(val seconds: Int) : Event

        /** Пользователь включил или выключил плавающий режим мобильного плеера. */
        data object PictureInPictureToggled : Event

        /** Пользователь включил или выключил удержание для блокировки и смены серии. */
        data object HoldToConfirmToggled : Event

        /** Пользователь выбрал режим принудительной ориентации плеера. */
        data class PlayerOrientationModeSelected(val mode: PlayerOrientationMode) : Event

        /** Пользователь изменил оформление субтитров (размер, цвет, фон, отступ снизу). */
        data class SubtitleStyleSelected(val settings: PlayerSubtitleStyleSettings) : Event

        /** Пользователь переключил перехват кнопок громкости в ТВ-плеере. */
        data object TvPlayerVolumeKeysToggled : Event

        data object AdvancedPlayerVolumeToggled : Event

        /** Пользователь переключил стабилизацию громкости (сжатие динамического диапазона). */
        data object VolumeStabilizationToggled : Event

        /** Пользователь выбрал режим улучшения видео. */
        data class VideoEnhancementModeSelected(val mode: VideoEnhancementMode) : Event

        /** Переключить отключение аудиофокуса (включение подтверждается диалогом на экране). */
        data object AudioFocusToggled : Event

        /** Пользователь запросил повторный показ обучения жестам мобильного плеера. */
        data object MobilePlayerGestureTutorialReset : Event

        /** Пользователь запросил повторный показ обучения управлению ТВ-плеером. */
        data object TvPlayerControlsTutorialReset : Event

        /** Пользователь запросил повторный показ онбординга (слайдов, подсказок и обучения плеера). */
        data object OnboardingReset : Event

        /** Пользователь переключил предложение следующей серии после завершения текущей. */
        data object SuggestNextEpisodeOnWatchedToggled : Event

        /** Пользователь переключил автоматическое добавление в «Смотрю» / «Просмотрено». */
        data object AutoManageLibraryListsToggled : Event

        /** Пользователь переключил пуши о новых сериях. */
        data class EpisodePushToggled(val enabled: Boolean) : Event

        /** Пользователь переключил локальный пуш о новых сериях из своих списков. */
        data class LibraryEpisodePushToggled(val enabled: Boolean) : Event

        /** Показан системный запрос разрешения на уведомления: запоминаем это. */
        data object NotificationPermissionRequested : Event

        /** Пользователь изменил пороги "просмотрено" (минуты до конца по длине серии). */
        data class WatchedThresholdsChanged(val thresholds: WatchedThresholds) : Event

        /** Пользователь изменил настройки торрент-источника (тумблер, адреса, ключ, индексатор). */
        data class TorrentSettingsChanged(val settings: TorrentSettings) : Event

        /** Пользователь нажал «Проверить TorrServer». */
        data object TorrServerCheckRequested : Event

        /** Пользователь изменил токен приложения Yani. */
        data class YaniApplicationTokenChanged(val token: String) : Event

        /** Пользователь переключил отображение входа и создания ключа доступа (Passkey). */
        data object YaniPasskeyAuthVisibleToggled : Event

        /** Пользователь выбрал язык интерфейса приложения; для применения нужен перезапуск. */
        data class InterfaceLanguageSelected(val language: AppInterfaceLanguage) : Event

        /** Пользователь выбрал язык контента Yani. */
        data class ContentLanguageSelected(val language: YaniContentLanguage) : Event

        /** Пользователь переместил вкладку библиотеки в указанном направлении. */
        data class LibraryTabMoved(
            val tab: LibraryTabKind,
            val direction: DetailsButtonMoveDirection,
        ) : Event

        /** Пользователь открыл экран настройки порядка вкладок библиотеки. */
        data object LibraryTabOrderScreenOpened : Event

        /** Пользователь перешёл к настройке порядка вкладок библиотеки. */
        data object LibraryTabOrderSelected : Event

        /** Пользователь сбросил порядок вкладок библиотеки к стандартному. */
        data object LibraryTabOrderReset : Event

        /** Пользователь включил или выключил блок главной. */
        data class HomeBlockToggled(val block: HomeBlockKind) : Event

        /** Пользователь переместил блок главной в указанном направлении. */
        data class HomeBlockMoved(
            val block: HomeBlockKind,
            val direction: DetailsButtonMoveDirection,
        ) : Event

        /** Пользователь открыл экран настройки блоков главной. */
        data object HomeBlocksScreenOpened : Event

        /** Пользователь перешёл к настройке блоков главной. */
        data object HomeBlocksSelected : Event

        /** Пользователь сбросил блоки главной к стандартным. */
        data object HomeBlocksReset : Event

        /** Пользователь включил или выключил блок экрана деталей. */
        data class DetailsSectionToggled(val section: DetailsSectionKind) : Event

        /** Пользователь переместил блок экрана деталей в указанном направлении. */
        data class DetailsSectionMoved(
            val section: DetailsSectionKind,
            val direction: DetailsButtonMoveDirection,
        ) : Event

        /** Пользователь открыл экран настройки блоков деталей. */
        data object DetailsSectionsScreenOpened : Event

        /** Пользователь перешёл к настройке блоков деталей. */
        data object DetailsSectionsSelected : Event

        /** Пользователь сбросил блоки деталей к стандартным. */
        data object DetailsSectionsReset : Event

        /** Пользователь открыл категорию настроек (мобильный интерфейс). */
        data class CategorySelected(val category: SettingsCategory) : Event

        /** Передача сессии на ТВ по локальной сети. */
        data object LoginOnTvSelected : Event

        /** Пользователь открыл экран импорта и экспорта списка аниме (Shikimori / MyAnimeList). */
        data object ListTransferSelected : Event
        data object GuestLibraryTransferSelected : Event

        /** Пользователь нажал «Очистить локальную библиотеку» (гостевые данные `ownerId = 0`). */
        data object ClearGuestDataRequested : Event

        /** Пользователь подтвердил удаление данных гостевой записи. */
        data object ClearGuestDataConfirmed : Event

        /** Пользователь отменил диалог очистки гостевой записи. */
        data object ClearGuestDataDismissed : Event

        data object VideoExportDirectorySelected : Event

        /** Пользователь переключил автоматическую выгрузку серии после скачивания. */
        data object VideoExportAutoToggled : Event
        data object VideoDownloadWifiOnlyToggled : Event
        data class VideoExportDirectoryGranted(val uri: String) : Event

        /** Пользователь запросил пересчёт размеров папок кэша. */
        data object CacheStorageRefreshRequested : Event

        /**
         * Пользователь попросил очистить кэш: картинки и локальные копии ответов сервера. Библиотека, прогресс
         * просмотра, «продолжить», загрузки и настройки остаются.
         */
        data object ClearCacheRequested : Event

        /** Пользователь переключил сохранение последнего поиска. */
        data object SaveLastSearchToggled : Event
        data object ReleaseHistorySelected : Event
        data object CheckUpdate : Event
        data object BetaUpdatesToggled : Event

        /** Пользователь переключил запись логов приложения в файл. */
        data object AppLogRecordingToggled : Event

        /** Пользователь подтвердил включение записи логов вместе с перезапуском приложения. */
        data object AppLogRecordingEnableConfirmed : Event

        /** Пользователь отказался от включения записи логов. */
        data object AppLogRecordingEnableDismissed : Event

        /** Пользователь переключил отображение информации о видео поверх плеера. */
        data object PlayerDiagnosticsOverlayToggled : Event

        /** Пользователь открыл «Что нового»: загрузить историю релизов, если её ещё нет. */
        data object ReleaseNotesRequested : Event
        data object MoreReleaseNotesRequested : Event

        /** Пользователь хочет передать дамп логов приложения (Share). */
        data object ShareLogsClicked : Event

        /** Пользователь хочет сохранить дамп логов в память устройства (когда Share недоступен). */
        data object SaveLogsClicked : Event

        /** Пользователь нажал «Создать автоматически» для персонального `X-Application` токена. */
        data object YaniApplicationTokenAutoCreateSelected : Event

        /** Раскрыть или свернуть список developer-приложений пользователя. */
        data object YaniDevAppsToggled : Event

        /** Обновить список developer-приложений пользователя. */
        data object YaniDevAppsRefreshRequested : Event

        /** Применить токен выбранного developer-приложения. */
        data class YaniDevAppApplySelected(val appId: Int) : Event

        /** Удалить выбранное developer-приложение. */
        data class YaniDevAppDeleteSelected(val appId: Int) : Event
    }

    sealed interface Effect : UiEffect {
        /** Сохранён новый тип интерфейса, приложение нужно запустить заново. */
        data object RestartApplication : Effect

        /** Нужен холодный старт: процесс будет убит и запущен заново (запись логов, язык интерфейса). */
        data object ColdRestartApplication : Effect
        data object OpenVideoExportDirectoryPicker : Effect
        data object VideoExportDirectorySelectionFailed : Effect

        /** Дамп логов готов: отдать [uri] в системный Share; без обработчика сохранить в память. */
        data class ShareLogs(val uri: String) : Effect

        /** Дамп логов сохранён в [path] (Share недоступен, например на ТВ-приставке). */
        data class LogsSaved(val path: String) : Effect
        data object LogsFailed : Effect

        /** Кэш очищен. */
        data object CacheCleared : Effect

        /** Кэш очистить не удалось. */
        data object CacheClearFailed : Effect

        /** Локальные данные гостевой записи очищены. */
        data object GuestDataCleared : Effect

        /** В гостевой записи нет данных для очистки. */
        data object GuestDataAlreadyEmpty : Effect

        /** Не удалось очистить данные гостевой записи. */
        data object GuestDataClearFailed : Effect
    }
}
