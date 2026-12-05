package su.afk.yummy.tv.feature.settings

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.feature.settings.model.DetailsButtonMoveDirection
import javax.inject.Inject

internal class SettingsAnalytics @Inject constructor(
    private val tracker: AnalyticsTracker,
) {
    /**
     * Пользователь открыл экран настроек.
     */
    fun eventScreenOpened() {
        tracker.track(EVENT_SCREEN_OPENED)
    }

    /** Пользователь изменил тип интерфейса приложения. */
    fun eventInterfaceModeSelected(mode: AppInterfaceMode) {
        tracker.track(
            EVENT_INTERFACE_MODE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to mode.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил тему приложения.
     *
     * Параметры: value.
     */
    fun eventAppThemeSelected(theme: AppTheme) {
        tracker.track(
            EVENT_APP_THEME_SELECTED,
            analyticsParamsOf(PARAM_VALUE to theme.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил цвет фона интерфейса.
     *
     * Параметры: value.
     */
    fun eventBackgroundStyleSelected(style: BackgroundStyle) {
        tracker.track(
            EVENT_BACKGROUND_STYLE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to style.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил стиль анимации переходов между экранами.
     *
     * Параметры: value.
     */
    fun eventNavTransitionStyleSelected(style: NavTransitionStyle) {
        tracker.track(
            EVENT_NAV_TRANSITION_STYLE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to style.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил размер карточек постеров.
     *
     * Параметры: value.
     */
    fun eventPosterCardSizeSelected(size: PosterCardSize) {
        tracker.track(
            EVENT_POSTER_CARD_SIZE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to size.name.lowercase()),
        )
    }

    /**
     * Пользователь выбрал раскладку карточек тайтлов в каталоге и коллекции.
     *
     * Параметры: value.
     */
    fun eventTitleCardLayoutSelected(layout: TitleCardLayout) {
        tracker.track(
            EVENT_TITLE_CARD_LAYOUT_SELECTED,
            analyticsParamsOf(PARAM_VALUE to layout.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил размер карточек продолжения просмотра в библиотеке.
     *
     * Параметры: value.
     */
    fun eventLibraryContinueWatchingCardSizeSelected(size: LibraryContinueWatchingCardSize) {
        tracker.track(
            EVENT_LIBRARY_CONTINUE_WATCHING_CARD_SIZE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to size.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил предпочитаемое качество видео.
     *
     * Параметры: value.
     */
    fun eventPreferredVideoQualitySelected(quality: PreferredVideoQuality) {
        tracker.track(
            EVENT_PREFERRED_VIDEO_QUALITY_SELECTED,
            analyticsParamsOf(PARAM_VALUE to quality.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил размер буфера плеера.
     *
     * Параметры: value.
     */
    fun eventPlayerBufferProfileSelected(profile: PlayerBufferProfile) {
        tracker.track(
            EVENT_PLAYER_BUFFER_PROFILE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to profile.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил User-Agent запросов к балансерам.
     *
     * Параметры: value.
     */
    fun eventBrowserUserAgentProfileSelected(profile: BrowserUserAgentProfile) {
        tracker.track(
            EVENT_BROWSER_USER_AGENT_SELECTED,
            analyticsParamsOf(PARAM_VALUE to profile.name.lowercase()),
        )
    }

    /**
     * Пользователь включил или выключил автопереход к следующей серии.
     *
     * Параметры: target_state.
     */
    fun eventWatchNextToggled(enabled: Boolean) {
        tracker.track(
            EVENT_WATCH_NEXT_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /**
     * Пользователь включил или выключил автопропуск опенингов и эндингов.
     *
     * Параметры: target_state.
     */
    fun eventAutoSkipOpeningsEndingsToggled(enabled: Boolean) {
        tracker.track(
            EVENT_AUTO_SKIP_OPENINGS_ENDINGS_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь изменил задержку перед автопропуском опенинга/эндинга. */
    fun eventAutoSkipDelayChanged(seconds: Int) {
        tracker.track(
            EVENT_AUTO_SKIP_DELAY_CHANGED,
            analyticsParamsOf(PARAM_VALUE to seconds),
        )
    }

    /** Пользователь включил или выключил автовоспроизведение следующей серии. */
    fun eventAutoPlayNextEpisodeToggled(enabled: Boolean) {
        tracker.track(
            EVENT_AUTO_PLAY_NEXT_EPISODE_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь изменил задержку перед авто-переключением на следующую серию. */
    fun eventNextEpisodeSwitchDelayChanged(seconds: Int) {
        tracker.track(
            EVENT_NEXT_EPISODE_SWITCH_DELAY_CHANGED,
            analyticsParamsOf(PARAM_VALUE to seconds),
        )
    }

    /** Пользователь изменил время, через которое скрываются контролы плеера. */
    fun eventPlayerControlsAutoHideChanged(seconds: Int) {
        tracker.track(
            EVENT_PLAYER_CONTROLS_AUTO_HIDE_CHANGED,
            analyticsParamsOf(PARAM_VALUE to seconds),
        )
    }

    /** Пользователь изменил пороги "просмотрено" (минуты до конца по длине серии). */
    fun eventWatchedThresholdsChanged(thresholds: WatchedThresholds) {
        tracker.track(
            EVENT_WATCHED_THRESHOLDS_CHANGED,
            analyticsParamsOf(
                PARAM_SHORT_MINUTES to thresholds.shortMinutes,
                PARAM_MEDIUM_MINUTES to thresholds.mediumMinutes,
                PARAM_LONG_MINUTES to thresholds.longMinutes,
            ),
        )
    }

    /** Пользователь включил или выключил плавающий режим мобильного плеера. */
    fun eventPictureInPictureToggled(enabled: Boolean) {
        tracker.track(
            EVENT_PICTURE_IN_PICTURE_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь изменил режим принудительной ориентации плеера. */
    fun eventPlayerOrientationModeSelected(mode: PlayerOrientationMode) {
        tracker.track(
            EVENT_PLAYER_ORIENTATION_MODE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to mode.name.lowercase()),
        )
    }

    /** Пользователь включил или выключил автовыгрузку серии после скачивания. */
    fun eventVideoExportAutoToggled(enabled: Boolean) {
        tracker.track(
            EVENT_VIDEO_EXPORT_AUTO_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил режим «загружать только по Wi-Fi». */
    fun eventVideoDownloadWifiOnlyToggled(enabled: Boolean) {
        tracker.track(
            EVENT_VIDEO_DOWNLOAD_WIFI_ONLY_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил перехват кнопок громкости в ТВ-плеере. */
    fun eventTvPlayerVolumeKeysToggled(enabled: Boolean) {
        tracker.track(
            EVENT_TV_PLAYER_VOLUME_KEYS_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил продвинутую (внутреннюю) громкость плеера. */
    fun eventAdvancedPlayerVolumeToggled(enabled: Boolean) {
        tracker.track(
            EVENT_ADVANCED_PLAYER_VOLUME_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил повторный показ обучения жестам мобильного плеера. */
    fun eventMobilePlayerGestureTutorialReset() {
        tracker.track(EVENT_MOBILE_PLAYER_GESTURE_TUTORIAL_RESET)
    }

    /** Пользователь включил повторный показ обучения управлению ТВ-плеером. */
    fun eventTvPlayerControlsTutorialReset() {
        tracker.track(EVENT_TV_PLAYER_CONTROLS_TUTORIAL_RESET)
    }

    /** Пользователь включил или выключил отображение года у тайтлов в каталоге. */
    fun eventShowCatalogTitleYearToggled(enabled: Boolean) {
        tracker.track(
            EVENT_SHOW_CATALOG_TITLE_YEAR_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил минималистичный вид деталки на ТВ. */
    fun eventMinimalDetailsToggled(enabled: Boolean) {
        tracker.track(
            EVENT_MINIMAL_DETAILS_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил пометки «филлер» и «рекап» у серий. */
    fun eventShowEpisodeFlagsToggled(enabled: Boolean) {
        tracker.track(
            EVENT_SHOW_EPISODE_FLAGS_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил отображение года у тайтлов в библиотеке. */
    fun eventShowLibraryTitleYearToggled(enabled: Boolean) {
        tracker.track(
            EVENT_SHOW_LIBRARY_TITLE_YEAR_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /**
     * Пользователь включил или выключил предложение следующей серии после завершения текущей.
     *
     * Параметры: target_state.
     */
    fun eventSuggestNextEpisodeOnWatchedToggled(enabled: Boolean) {
        tracker.track(
            EVENT_SUGGEST_NEXT_EPISODE_ON_WATCHED_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /**
     * Пользователь включил или выключил автоматическое добавление в «Смотрю» / «Просмотрено».
     *
     * Параметры: target_state.
     */
    fun eventAutoManageLibraryListsToggled(enabled: Boolean) {
        tracker.track(
            EVENT_AUTO_MANAGE_LIBRARY_LISTS_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /**
     * Пользователь включил или выключил пуши о новых сериях.
     *
     * Параметры: target_state.
     */
    fun eventEpisodePushToggled(enabled: Boolean) {
        tracker.track(
            EVENT_EPISODE_PUSH_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /**
     * Пользователь включил или выключил локальный пуш о новых сериях из своих списков.
     *
     * Параметры: target_state.
     */
    fun eventLibraryEpisodePushToggled(enabled: Boolean) {
        tracker.track(
            EVENT_LIBRARY_EPISODE_PUSH_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь изменил язык интерфейса приложения. */
    fun eventInterfaceLanguageSelected(language: AppInterfaceLanguage) {
        tracker.track(
            EVENT_INTERFACE_LANGUAGE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to language.name.lowercase()),
        )
    }

    /**
     * Пользователь изменил язык контента Yani.
     *
     * Параметры: value.
     */
    fun eventContentLanguageSelected(language: YaniContentLanguage) {
        tracker.track(
            EVENT_CONTENT_LANGUAGE_SELECTED,
            analyticsParamsOf(PARAM_VALUE to language.name.lowercase()),
        )
    }

    /**
     * Пользователь открыл экран настройки порядка вкладок библиотеки.
     */
    fun eventLibraryTabOrderScreenOpened() {
        tracker.track(EVENT_LIBRARY_TAB_ORDER_SCREEN_OPENED)
    }

    /**
     * Пользователь изменил порядок вкладок библиотеки.
     *
     * Параметры: tab, direction.
     */
    fun eventLibraryTabMoved(
        tab: LibraryTabKind,
        direction: DetailsButtonMoveDirection
    ) {
        tracker.track(
            EVENT_LIBRARY_TAB_ORDER_MOVED,
            analyticsParamsOf(
                PARAM_TAB to tab.name.lowercase(),
                PARAM_DIRECTION to direction.name.lowercase(),
            ),
        )
    }

    /** Пользователь открыл экран настройки блоков главной. */
    fun eventHomeBlocksScreenOpened() {
        tracker.track(EVENT_HOME_BLOCKS_SCREEN_OPENED)
    }

    /** Пользователь включил или выключил блок главной. Параметры: block. */
    fun eventHomeBlockToggled(block: HomeBlockKind) {
        tracker.track(EVENT_HOME_BLOCK_TOGGLED, analyticsParamsOf(PARAM_BLOCK to block.name.lowercase()))
    }

    /** Пользователь изменил порядок блоков главной. Параметры: block, direction. */
    fun eventHomeBlockMoved(block: HomeBlockKind, direction: DetailsButtonMoveDirection) {
        tracker.track(
            EVENT_HOME_BLOCK_MOVED,
            analyticsParamsOf(
                PARAM_BLOCK to block.name.lowercase(),
                PARAM_DIRECTION to direction.name.lowercase(),
            ),
        )
    }

    /** Пользователь сбросил блоки главной. */
    fun eventHomeBlocksReset() {
        tracker.track(EVENT_HOME_BLOCKS_RESET)
    }

    /** Пользователь открыл экран настройки блоков деталей. */
    fun eventDetailsSectionsScreenOpened() {
        tracker.track(EVENT_DETAILS_SECTIONS_SCREEN_OPENED)
    }

    /** Пользователь включил или выключил блок деталей. Параметры: block. */
    fun eventDetailsSectionToggled(section: DetailsSectionKind) {
        tracker.track(EVENT_DETAILS_SECTION_TOGGLED, analyticsParamsOf(PARAM_BLOCK to section.name.lowercase()))
    }

    /** Пользователь изменил порядок блоков деталей. Параметры: block, direction. */
    fun eventDetailsSectionMoved(section: DetailsSectionKind, direction: DetailsButtonMoveDirection) {
        tracker.track(
            EVENT_DETAILS_SECTION_MOVED,
            analyticsParamsOf(
                PARAM_BLOCK to section.name.lowercase(),
                PARAM_DIRECTION to direction.name.lowercase(),
            ),
        )
    }

    /** Пользователь сбросил блоки деталей. */
    fun eventDetailsSectionsReset() {
        tracker.track(EVENT_DETAILS_SECTIONS_RESET)
    }

    /**
     * Пользователь сбросил порядок вкладок библиотеки.
     */
    fun eventLibraryTabOrderReset() {
        tracker.track(EVENT_LIBRARY_TAB_ORDER_RESET)
    }

    /**
     * Пользователь запросил отображение preview channel на Android TV.
     */
    fun eventRequestPreviewChannelBrowsable() {
        tracker.track(EVENT_REQUEST_PREVIEW_CHANNEL_BROWSABLE)
    }

    /** Пользователь включил или выключил сохранение последнего поиска. */
    fun eventSaveLastSearchToggled(enabled: Boolean) {
        tracker.track(
            EVENT_SAVE_LAST_SEARCH_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил бета-канал обновлений. */
    fun eventBetaUpdatesToggled(enabled: Boolean) {
        tracker.track(
            EVENT_BETA_UPDATES_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил торрент-источник. */
    fun eventTorrentToggled(enabled: Boolean) {
        tracker.track(
            EVENT_TORRENT_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил запись логов приложения в файл. */
    fun eventAppLogRecordingToggled(enabled: Boolean) {
        tracker.track(
            EVENT_APP_LOG_RECORDING_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    /** Пользователь включил или выключил отображение информации о видео поверх плеера. */
    fun eventPlayerDiagnosticsOverlayToggled(enabled: Boolean) {
        tracker.track(
            EVENT_PLAYER_DIAGNOSTICS_OVERLAY_TOGGLED,
            analyticsParamsOf(PARAM_TARGET_STATE to enabled),
        )
    }

    internal companion object {
        private const val PARAM_ACTION = "action"
        private const val PARAM_DIRECTION = "direction"
        private const val PARAM_BLOCK = "block"
        private const val PARAM_TAB = "tab"
        private const val PARAM_TARGET_STATE = "target_state"
        private const val PARAM_VALUE = "value"
        private const val PARAM_SHORT_MINUTES = "short_minutes"
        private const val PARAM_MEDIUM_MINUTES = "medium_minutes"
        private const val PARAM_LONG_MINUTES = "long_minutes"

        const val EVENT_APP_THEME_SELECTED = "settings_app_theme_selected"
        const val EVENT_BACKGROUND_STYLE_SELECTED = "settings_background_style_selected"
        const val EVENT_NAV_TRANSITION_STYLE_SELECTED = "settings_nav_transition_style_selected"
        const val EVENT_AUTO_SKIP_OPENINGS_ENDINGS_TOGGLED =
            "settings_auto_skip_openings_endings_toggled"
        const val EVENT_AUTO_SKIP_DELAY_CHANGED = "settings_auto_skip_delay_changed"
        const val EVENT_CONTENT_LANGUAGE_SELECTED = "settings_content_language_selected"
        const val EVENT_INTERFACE_LANGUAGE_SELECTED = "settings_interface_language_selected"
        const val EVENT_LIBRARY_TAB_ORDER_MOVED = "settings_library_tab_order_moved"
        const val EVENT_HOME_BLOCKS_SCREEN_OPENED = "settings_home_blocks_screen"
        const val EVENT_HOME_BLOCK_TOGGLED = "settings_home_block_toggled"
        const val EVENT_HOME_BLOCK_MOVED = "settings_home_block_moved"
        const val EVENT_HOME_BLOCKS_RESET = "settings_home_blocks_reset"
        const val EVENT_DETAILS_SECTIONS_SCREEN_OPENED = "settings_details_sections_screen"
        const val EVENT_DETAILS_SECTION_TOGGLED = "settings_details_section_toggled"
        const val EVENT_DETAILS_SECTION_MOVED = "settings_details_section_moved"
        const val EVENT_DETAILS_SECTIONS_RESET = "settings_details_sections_reset"
        const val EVENT_LIBRARY_TAB_ORDER_RESET = "settings_library_tab_order_reset"
        const val EVENT_LIBRARY_TAB_ORDER_SCREEN_OPENED = "settings_library_tab_order_screen"
        const val EVENT_INTERFACE_MODE_SELECTED = "settings_interface_mode_selected"
        const val EVENT_SCREEN_OPENED = "settings_screen"
        const val EVENT_SHOW_CATALOG_TITLE_YEAR_TOGGLED =
            "settings_show_top_title_year_toggled"
        const val EVENT_MINIMAL_DETAILS_TOGGLED = "settings_minimal_details_toggled"
        const val EVENT_SHOW_EPISODE_FLAGS_TOGGLED =
            "settings_show_episode_flags_toggled"
        const val EVENT_SHOW_LIBRARY_TITLE_YEAR_TOGGLED =
            "settings_show_library_title_year_toggled"
        const val EVENT_LIBRARY_CONTINUE_WATCHING_CARD_SIZE_SELECTED =
            "settings_library_continue_watching_card_size_selected"
        const val EVENT_POSTER_CARD_SIZE_SELECTED = "settings_poster_card_size_selected"
        const val EVENT_TITLE_CARD_LAYOUT_SELECTED = "settings_title_card_layout_selected"
        const val EVENT_PLAYER_BUFFER_PROFILE_SELECTED = "settings_player_buffer_profile_selected"
        const val EVENT_BROWSER_USER_AGENT_SELECTED = "settings_browser_user_agent_selected"
        const val EVENT_PREFERRED_VIDEO_QUALITY_SELECTED =
            "settings_preferred_video_quality_selected"
        const val EVENT_REQUEST_PREVIEW_CHANNEL_BROWSABLE =
            "settings_request_preview_channel_browsable"
        const val EVENT_SUGGEST_NEXT_EPISODE_ON_WATCHED_TOGGLED =
            "settings_suggest_next_episode_on_watched_toggled"
        const val EVENT_AUTO_MANAGE_LIBRARY_LISTS_TOGGLED =
            "settings_auto_manage_library_lists_toggled"
        const val EVENT_EPISODE_PUSH_TOGGLED = "settings_episode_push_toggled"
        const val EVENT_LIBRARY_EPISODE_PUSH_TOGGLED = "settings_library_episode_push_toggled"
        const val EVENT_AUTO_PLAY_NEXT_EPISODE_TOGGLED =
            "settings_auto_play_next_episode_toggled"
        const val EVENT_WATCHED_THRESHOLDS_CHANGED = "settings_watched_thresholds_changed"
        const val EVENT_NEXT_EPISODE_SWITCH_DELAY_CHANGED =
            "settings_next_episode_switch_delay_changed"
        const val EVENT_PLAYER_CONTROLS_AUTO_HIDE_CHANGED =
            "settings_player_controls_auto_hide_changed"
        const val EVENT_PICTURE_IN_PICTURE_TOGGLED =
            "settings_picture_in_picture_toggled"
        const val EVENT_PLAYER_ORIENTATION_MODE_SELECTED =
            "settings_player_orientation_mode_selected"
        const val EVENT_VIDEO_EXPORT_AUTO_TOGGLED = "settings_video_export_auto_toggled"
        const val EVENT_VIDEO_DOWNLOAD_WIFI_ONLY_TOGGLED = "settings_video_download_wifi_only_toggled"
        const val EVENT_TV_PLAYER_VOLUME_KEYS_TOGGLED =
            "settings_tv_player_volume_keys_toggled"
        const val EVENT_ADVANCED_PLAYER_VOLUME_TOGGLED =
            "settings_advanced_player_volume_toggled"
        const val EVENT_MOBILE_PLAYER_GESTURE_TUTORIAL_RESET =
            "settings_mobile_player_gesture_tutorial_reset"
        const val EVENT_TV_PLAYER_CONTROLS_TUTORIAL_RESET =
            "settings_tv_player_controls_tutorial_reset"
        const val EVENT_WATCH_NEXT_TOGGLED = "settings_watch_next_toggled"
        const val EVENT_SAVE_LAST_SEARCH_TOGGLED = "settings_save_last_search_toggled"
        const val EVENT_BETA_UPDATES_TOGGLED = "settings_beta_updates_toggled"
        const val EVENT_TORRENT_TOGGLED = "settings_torrent_toggled"
        const val EVENT_APP_LOG_RECORDING_TOGGLED = "settings_app_log_recording_toggled"
        const val EVENT_PLAYER_DIAGNOSTICS_OVERLAY_TOGGLED =
            "settings_player_diagnostics_overlay_toggled"
    }
}
