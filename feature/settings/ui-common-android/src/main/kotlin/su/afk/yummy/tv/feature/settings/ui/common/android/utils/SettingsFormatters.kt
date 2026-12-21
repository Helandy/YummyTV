package su.afk.yummy.tv.feature.settings.ui.common.android.utils

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.theme.isDynamicColorSupported
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleBackground
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleEdge
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleTextColor
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.settings.TorrentSort
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_background_amoled
import su.afk.yummy.tv.feature.settings.resources.settings_background_amoled_hint
import su.afk.yummy.tv.feature.settings.resources.settings_background_dark
import su.afk.yummy.tv.feature.settings.resources.settings_background_dark_hint
import su.afk.yummy.tv.feature.settings.resources.settings_background_light
import su.afk.yummy.tv.feature.settings.resources.settings_background_light_hint
import su.afk.yummy.tv.feature.settings.resources.settings_background_system
import su.afk.yummy.tv.feature.settings.resources.settings_background_system_hint
import su.afk.yummy.tv.feature.settings.resources.settings_browser_user_agent_android_chrome
import su.afk.yummy.tv.feature.settings.resources.settings_browser_user_agent_linux_chrome
import su.afk.yummy.tv.feature.settings.resources.settings_browser_user_agent_windows_chrome
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_folder_database
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_folder_downloads
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_folder_exports
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_folder_images
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_folder_player
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_english
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_russian
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_ukrainian
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_collections
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_comments
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_description
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_info
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_rating
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_reviews
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_screenshots
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_similar
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_universe
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_video
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_announcements
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_collections
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_hero
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_my_new_episodes
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_releases
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_titles
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_quick_actions
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_recommendations
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_english
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_russian
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_system
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_ukrainian
import su.afk.yummy.tv.feature.settings.resources.settings_interface_mobile
import su.afk.yummy.tv.feature.settings.resources.settings_interface_tv
import su.afk.yummy.tv.feature.settings.resources.settings_library_continue_watching_card_size_compact
import su.afk.yummy.tv.feature.settings.resources.settings_library_continue_watching_card_size_large
import su.afk.yummy.tv.feature.settings.resources.settings_library_continue_watching_card_size_standard
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_completed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_dropped
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_favorites
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_history
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_planned
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_postponed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_watching
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_fade_scale
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_fade_scale_hint
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_none
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_slide
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_slide_hint
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_source_dropped
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_source_favorites
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_source_postponed
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_all
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_empty
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_instant
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_seconds
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_details
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_large
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_large_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_medium
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_medium_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_minimal
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_minimal_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_small
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_small_hint
import su.afk.yummy.tv.feature.settings.resources.settings_poster_card_size_compact
import su.afk.yummy.tv.feature.settings.resources.settings_poster_card_size_large
import su.afk.yummy.tv.feature.settings.resources.settings_poster_card_size_standard
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_1080
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_1440
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_2160
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_360
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_480
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_720
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_best
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_fallback_hint
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations_halloween
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations_new_year
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations_off_season
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_background_none
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_background_solid
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_background_translucent
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_blue
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_cyan
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_green
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_orange
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_pink
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_purple
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_red
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_white
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_yellow
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_none
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_outline
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_shadow
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_percent
import su.afk.yummy.tv.feature.settings.resources.settings_theme_dynamic
import su.afk.yummy.tv.feature.settings.resources.settings_theme_dynamic_hint
import su.afk.yummy.tv.feature.settings.resources.settings_theme_forest
import su.afk.yummy.tv.feature.settings.resources.settings_theme_gold
import su.afk.yummy.tv.feature.settings.resources.settings_theme_graphite
import su.afk.yummy.tv.feature.settings.resources.settings_theme_lavender
import su.afk.yummy.tv.feature.settings.resources.settings_theme_mint
import su.afk.yummy.tv.feature.settings.resources.settings_theme_ocean
import su.afk.yummy.tv.feature.settings.resources.settings_theme_ruby
import su.afk.yummy.tv.feature.settings.resources.settings_theme_sakura
import su.afk.yummy.tv.feature.settings.resources.settings_theme_sunset
import su.afk.yummy.tv.feature.settings.resources.settings_theme_warm_amber
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_row
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_row_hint
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_tile
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_tile_hint
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_seeders
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_seeders_hint
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_size
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_title_name
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_off
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_quality
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_sharpen
@Composable
fun SeasonalTheme.enabledHint(): String = stringResource(
    when (this) {
        SeasonalTheme.HALLOWEEN -> Res.string.settings_seasonal_decorations_halloween
        SeasonalTheme.NEW_YEAR -> Res.string.settings_seasonal_decorations_new_year
        SeasonalTheme.NONE -> Res.string.settings_seasonal_decorations_off_season
    },
)

/** Строка по id или пустая, если у варианта нет подписи: пустая подпись в строках настроек не рисуется. */
@Composable
fun optionalStringResource(id: StringResource?): String = id?.let { stringResource(it) }.orEmpty()

@Composable
fun AppInterfaceMode.label(): String = stringResource(
    when (this) {
        AppInterfaceMode.MOBILE -> Res.string.settings_interface_mobile
        AppInterfaceMode.TV -> Res.string.settings_interface_tv
    },
)

/**
 * Темы, доступные в мобильном выборе: системная палитра есть только с Android 12,
 * на более старых версиях её прячем, чтобы не предлагать пустой выбор.
 */
val availableAppThemes: List<AppTheme>
    get() = if (isDynamicColorSupported) {
        AppTheme.entries
    } else {
        AppTheme.entries.filter { it != AppTheme.DYNAMIC }
    }

@Composable
fun AppTheme.label(): String = stringResource(
    when (this) {
        AppTheme.WARM_AMBER -> Res.string.settings_theme_warm_amber
        AppTheme.SAKURA -> Res.string.settings_theme_sakura
        AppTheme.MINT -> Res.string.settings_theme_mint
        AppTheme.OCEAN -> Res.string.settings_theme_ocean
        AppTheme.GRAPHITE -> Res.string.settings_theme_graphite
        AppTheme.LAVENDER -> Res.string.settings_theme_lavender
        AppTheme.RUBY -> Res.string.settings_theme_ruby
        AppTheme.FOREST -> Res.string.settings_theme_forest
        AppTheme.SUNSET -> Res.string.settings_theme_sunset
        AppTheme.GOLD -> Res.string.settings_theme_gold
        AppTheme.DYNAMIC -> Res.string.settings_theme_dynamic
    },
)

@Composable
fun AppTheme.hint(): String = optionalStringResource(
    when (this) {
        AppTheme.WARM_AMBER -> null
        AppTheme.SAKURA -> null
        AppTheme.MINT -> null
        AppTheme.OCEAN -> null
        AppTheme.GRAPHITE -> null
        AppTheme.LAVENDER -> null
        AppTheme.RUBY -> null
        AppTheme.FOREST -> null
        AppTheme.SUNSET -> null
        AppTheme.GOLD -> null
        AppTheme.DYNAMIC -> Res.string.settings_theme_dynamic_hint
    },
)

@Composable
fun BackgroundStyle.label(): String = stringResource(
    when (this) {
        BackgroundStyle.SYSTEM -> Res.string.settings_background_system
        BackgroundStyle.LIGHT -> Res.string.settings_background_light
        BackgroundStyle.DARK -> Res.string.settings_background_dark
        BackgroundStyle.AMOLED -> Res.string.settings_background_amoled
    },
)

@Composable
fun BackgroundStyle.hint(): String = optionalStringResource(
    when (this) {
        BackgroundStyle.SYSTEM -> Res.string.settings_background_system_hint
        BackgroundStyle.LIGHT -> Res.string.settings_background_light_hint
        BackgroundStyle.DARK -> Res.string.settings_background_dark_hint
        BackgroundStyle.AMOLED -> Res.string.settings_background_amoled_hint
    },
)

@Composable
fun NavTransitionStyle.label(): String = stringResource(
    when (this) {
        NavTransitionStyle.SLIDE -> Res.string.settings_nav_transition_slide
        NavTransitionStyle.FADE_SCALE -> Res.string.settings_nav_transition_fade_scale
        NavTransitionStyle.NONE -> Res.string.settings_nav_transition_none
    },
)

@Composable
fun NavTransitionStyle.hint(): String = optionalStringResource(
    when (this) {
        NavTransitionStyle.SLIDE -> Res.string.settings_nav_transition_slide_hint
        NavTransitionStyle.FADE_SCALE -> Res.string.settings_nav_transition_fade_scale_hint
        NavTransitionStyle.NONE -> null
    },
)

@Composable
fun TorrentSort.label(): String = stringResource(
    when (this) {
        TorrentSort.SEEDERS -> Res.string.settings_torrent_sort_seeders
        TorrentSort.SIZE -> Res.string.settings_torrent_sort_size
        TorrentSort.TITLE -> Res.string.settings_torrent_sort_title_name
    },
)

@Composable
fun TorrentSort.hint(): String = optionalStringResource(
    when (this) {
        TorrentSort.SEEDERS -> Res.string.settings_torrent_sort_seeders_hint
        TorrentSort.SIZE -> null
        TorrentSort.TITLE -> null
    },
)

@Composable
fun TitleCardLayout.label(): String = stringResource(
    when (this) {
        TitleCardLayout.TILE -> Res.string.settings_title_card_layout_tile
        TitleCardLayout.ROW -> Res.string.settings_title_card_layout_row
    },
)

@Composable
fun TitleCardLayout.hint(): String = stringResource(
    when (this) {
        TitleCardLayout.TILE -> Res.string.settings_title_card_layout_tile_hint
        TitleCardLayout.ROW -> Res.string.settings_title_card_layout_row_hint
    },
)

@Composable
fun PosterCardSize.label(): String = stringResource(
    when (this) {
        PosterCardSize.COMPACT -> Res.string.settings_poster_card_size_compact
        PosterCardSize.STANDARD -> Res.string.settings_poster_card_size_standard
        PosterCardSize.LARGE -> Res.string.settings_poster_card_size_large
    },
)


@Composable
fun LibraryContinueWatchingCardSize.label(): String = stringResource(
    when (this) {
        LibraryContinueWatchingCardSize.COMPACT ->
            Res.string.settings_library_continue_watching_card_size_compact

        LibraryContinueWatchingCardSize.STANDARD ->
            Res.string.settings_library_continue_watching_card_size_standard

        LibraryContinueWatchingCardSize.LARGE ->
            Res.string.settings_library_continue_watching_card_size_large
    },
)

@Composable
fun PreferredVideoQuality.label(): String = stringResource(
    when (this) {
        PreferredVideoQuality.BEST -> Res.string.settings_preferred_video_quality_best
        PreferredVideoQuality.P2160 -> Res.string.settings_preferred_video_quality_2160
        PreferredVideoQuality.P1440 -> Res.string.settings_preferred_video_quality_1440
        PreferredVideoQuality.P1080 -> Res.string.settings_preferred_video_quality_1080
        PreferredVideoQuality.P720 -> Res.string.settings_preferred_video_quality_720
        PreferredVideoQuality.P480 -> Res.string.settings_preferred_video_quality_480
        PreferredVideoQuality.P360 -> Res.string.settings_preferred_video_quality_360
    },
)

@Composable
fun PreferredVideoQuality.hint(): String = optionalStringResource(
    when (this) {
        PreferredVideoQuality.BEST -> null
        PreferredVideoQuality.P2160,
        PreferredVideoQuality.P1440,
        PreferredVideoQuality.P1080,
        PreferredVideoQuality.P720,
        PreferredVideoQuality.P480,
        PreferredVideoQuality.P360,
        -> Res.string.settings_preferred_video_quality_fallback_hint
    },
)

/** Порядок значений слайдера качества видео: от худшего к «Авто» (лучшее). */
val videoQualitySliderEntries: List<PreferredVideoQuality> = listOf(
    PreferredVideoQuality.P360,
    PreferredVideoQuality.P480,
    PreferredVideoQuality.P720,
    PreferredVideoQuality.P1080,
    PreferredVideoQuality.P1440,
    PreferredVideoQuality.P2160,
    PreferredVideoQuality.BEST,
)

/** Названия языков даны на самих языках, чтобы при ошибочном выборе их можно было узнать. */
@Composable
fun AppInterfaceLanguage.label(): String = stringResource(
    when (this) {
        AppInterfaceLanguage.SYSTEM -> Res.string.settings_interface_language_system
        AppInterfaceLanguage.RUSSIAN -> Res.string.settings_interface_language_russian
        AppInterfaceLanguage.ENGLISH -> Res.string.settings_interface_language_english
        AppInterfaceLanguage.UKRAINIAN -> Res.string.settings_interface_language_ukrainian
    },
)

@Composable
fun YaniContentLanguage.label(): String = stringResource(
    when (this) {
        YaniContentLanguage.RUSSIAN -> Res.string.settings_content_language_russian
        YaniContentLanguage.ENGLISH -> Res.string.settings_content_language_english
        YaniContentLanguage.UKRAINIAN -> Res.string.settings_content_language_ukrainian
    },
)

/** Дружелюбная подпись папки кэша; неизвестные имена показываются как есть. */
@Composable
fun cacheStorageFolderLabel(id: String): String = when (id) {
    "image_cache" -> stringResource(Res.string.settings_cache_storage_folder_images)
    "player_streaming_cache" -> stringResource(Res.string.settings_cache_storage_folder_player)
    "video_download_cache" -> stringResource(Res.string.settings_cache_storage_folder_downloads)
    "video_exports", "list_exports" -> stringResource(Res.string.settings_cache_storage_folder_exports)
    else -> if (id.startsWith("yummy_cache.db")) {
        stringResource(Res.string.settings_cache_storage_folder_database)
    } else {
        id
    }
}

@Composable
fun Int.toSubtitlePercentText(): String =
    stringResource(Res.string.settings_subtitle_percent, this)

@Composable
fun PlayerSubtitleTextColor.label(): String = stringResource(
    when (this) {
        PlayerSubtitleTextColor.WHITE -> Res.string.settings_subtitle_color_white
        PlayerSubtitleTextColor.YELLOW -> Res.string.settings_subtitle_color_yellow
        PlayerSubtitleTextColor.CYAN -> Res.string.settings_subtitle_color_cyan
        PlayerSubtitleTextColor.GREEN -> Res.string.settings_subtitle_color_green
        PlayerSubtitleTextColor.ORANGE -> Res.string.settings_subtitle_color_orange
        PlayerSubtitleTextColor.RED -> Res.string.settings_subtitle_color_red
        PlayerSubtitleTextColor.PINK -> Res.string.settings_subtitle_color_pink
        PlayerSubtitleTextColor.PURPLE -> Res.string.settings_subtitle_color_purple
        PlayerSubtitleTextColor.BLUE -> Res.string.settings_subtitle_color_blue
    },
)

/** Реальный цвет субтитров в плеере — используется, чтобы показать превью прямо в списке выбора. */
val PlayerSubtitleTextColor.color: Color get() = Color(argb)

@Composable
fun PlayerSubtitleBackground.label(): String = stringResource(
    when (this) {
        PlayerSubtitleBackground.NONE -> Res.string.settings_subtitle_background_none
        PlayerSubtitleBackground.TRANSLUCENT -> Res.string.settings_subtitle_background_translucent
        PlayerSubtitleBackground.SOLID -> Res.string.settings_subtitle_background_solid
    },
)

@Composable
fun PlayerBufferProfile.label(): String = stringResource(
    when (this) {
        PlayerBufferProfile.MINIMAL -> Res.string.settings_player_buffer_minimal
        PlayerBufferProfile.SMALL -> Res.string.settings_player_buffer_small
        PlayerBufferProfile.MEDIUM -> Res.string.settings_player_buffer_medium
        PlayerBufferProfile.LARGE -> Res.string.settings_player_buffer_large
    },
)

@Composable
fun PlayerBufferProfile.hint(): String = stringResource(
    when (this) {
        PlayerBufferProfile.MINIMAL -> Res.string.settings_player_buffer_minimal_hint
        PlayerBufferProfile.SMALL -> Res.string.settings_player_buffer_small_hint
        PlayerBufferProfile.MEDIUM -> Res.string.settings_player_buffer_medium_hint
        PlayerBufferProfile.LARGE -> Res.string.settings_player_buffer_large_hint
    },
)

/** Мин/макс длительность буфера в секундах и целевой размер буфера в МБ. */
@Composable
fun PlayerBufferProfile.detailsText(): String = stringResource(
    Res.string.settings_player_buffer_details,
    label(),
    minBufferMs / 1000,
    maxBufferMs / 1000,
    targetBufferBytes / (1024 * 1024),
)

@Composable
fun BrowserUserAgentProfile.label(): String = stringResource(
    when (this) {
        BrowserUserAgentProfile.WINDOWS_CHROME -> Res.string.settings_browser_user_agent_windows_chrome
        BrowserUserAgentProfile.LINUX_CHROME -> Res.string.settings_browser_user_agent_linux_chrome
        BrowserUserAgentProfile.ANDROID_CHROME -> Res.string.settings_browser_user_agent_android_chrome
    },
)

@Composable
fun Int.toNextEpisodeSwitchDelayText(): String =
    if (this <= 0) {
        stringResource(Res.string.settings_next_episode_switch_delay_instant)
    } else {
        stringResource(Res.string.settings_next_episode_switch_delay_seconds, this)
    }

/** Название списка пользователя в настройке блока новых серий. */
@Composable
fun NewEpisodesSource.label(): String = stringResource(
    when (this) {
        NewEpisodesSource.WATCHING -> Res.string.settings_library_tab_watching
        NewEpisodesSource.PLANNED -> Res.string.settings_library_tab_planned
        NewEpisodesSource.COMPLETED -> Res.string.settings_library_tab_completed
        NewEpisodesSource.POSTPONED -> Res.string.settings_new_episodes_source_postponed
        NewEpisodesSource.DROPPED -> Res.string.settings_new_episodes_source_dropped
        NewEpisodesSource.FAVORITES -> Res.string.settings_new_episodes_source_favorites
    },
)

/** Значение строки «Списки для блока»: выбранные списки через запятую либо «ничего не выбрано». */
@Composable
fun Set<NewEpisodesSource>.newEpisodesSourcesValue(): String =
    if (isEmpty()) {
        stringResource(Res.string.settings_new_episodes_sources_empty)
    } else if (size == NewEpisodesSource.entries.size) {
        // Шесть названий подряд не влезают в строку — когда выбрано всё, достаточно «Все списки».
        stringResource(Res.string.settings_new_episodes_sources_all)
    } else {
        // Порядок берём у enum, чтобы подпись не прыгала при изменении набора. Склеиваем циклом:
        // label() — composable, а внутри лямбды joinToString его не вызвать.
        val labels = mutableListOf<String>()
        for (source in NewEpisodesSource.entries) {
            if (source in this) labels += source.label()
        }
        labels.joinToString(", ")
    }

@Composable
fun HomeBlockKind.label(): String = stringResource(
    when (this) {
        HomeBlockKind.HERO -> Res.string.settings_home_block_hero
        HomeBlockKind.CONTINUE_WATCHING -> Res.string.settings_home_block_continue_watching
        HomeBlockKind.MY_NEW_EPISODES -> Res.string.settings_home_block_my_new_episodes
        HomeBlockKind.NEW_RELEASES -> Res.string.settings_home_block_new_releases
        HomeBlockKind.NEW_TITLES -> Res.string.settings_home_block_new_titles
        HomeBlockKind.RECOMMENDATIONS -> Res.string.settings_home_block_recommendations
        HomeBlockKind.ANNOUNCEMENTS -> Res.string.settings_home_block_announcements
        HomeBlockKind.COLLECTIONS -> Res.string.settings_home_block_collections
        HomeBlockKind.QUICK_ACTIONS -> Res.string.settings_home_block_quick_actions
    },
)

@Composable
fun DetailsSectionKind.label(): String = stringResource(
    when (this) {
        DetailsSectionKind.INFO -> Res.string.settings_details_section_info
        DetailsSectionKind.DESCRIPTION -> Res.string.settings_details_section_description
        DetailsSectionKind.SCREENSHOTS -> Res.string.settings_details_section_screenshots
        DetailsSectionKind.VIDEO -> Res.string.settings_details_section_video
        DetailsSectionKind.RATING -> Res.string.settings_details_section_rating
        DetailsSectionKind.UNIVERSE -> Res.string.settings_details_section_universe
        DetailsSectionKind.SIMILAR -> Res.string.settings_details_section_similar
        DetailsSectionKind.COLLECTIONS -> Res.string.settings_details_section_collections
        DetailsSectionKind.REVIEWS -> Res.string.settings_details_section_reviews
        DetailsSectionKind.COMMENTS -> Res.string.settings_details_section_comments
    },
)

@Composable
fun LibraryTabKind.label(): String = stringResource(
    when (this) {
        LibraryTabKind.HISTORY -> Res.string.settings_library_tab_history
        LibraryTabKind.CONTINUE_WATCHING -> Res.string.settings_library_tab_continue_watching
        LibraryTabKind.FAVORITES -> Res.string.settings_library_tab_favorites
        LibraryTabKind.WATCHING -> Res.string.settings_library_tab_watching
        LibraryTabKind.PLANNED -> Res.string.settings_library_tab_planned
        LibraryTabKind.COMPLETED -> Res.string.settings_library_tab_completed
        LibraryTabKind.POSTPONED -> Res.string.settings_library_tab_postponed
        LibraryTabKind.DROPPED -> Res.string.settings_library_tab_dropped
    },
)

@Composable
fun PlayerSubtitleEdge.label(): String = stringResource(
    when (this) {
        PlayerSubtitleEdge.NONE -> Res.string.settings_subtitle_edge_none
        PlayerSubtitleEdge.OUTLINE -> Res.string.settings_subtitle_edge_outline
        PlayerSubtitleEdge.SHADOW -> Res.string.settings_subtitle_edge_shadow
    },
)

/** Название режима улучшения видео. */
@Composable
fun VideoEnhancementMode.label(): String = stringResource(
    when (this) {
        VideoEnhancementMode.OFF -> Res.string.settings_video_enhancement_off
        VideoEnhancementMode.SHARPEN -> Res.string.settings_video_enhancement_sharpen
        VideoEnhancementMode.QUALITY -> Res.string.settings_video_enhancement_quality
    },
)
