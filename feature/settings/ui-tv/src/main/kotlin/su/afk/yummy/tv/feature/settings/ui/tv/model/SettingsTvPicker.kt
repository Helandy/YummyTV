package su.afk.yummy.tv.feature.settings.ui.tv.model

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_title
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_title
import su.afk.yummy.tv.feature.settings.resources.settings_tab_background
import su.afk.yummy.tv.feature.settings.resources.settings_tab_interface
import su.afk.yummy.tv.feature.settings.resources.settings_tab_theme
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_title
/** Пункты ТВ-настроек с выбором из вариантов: по OK варианты открываются в третьей колонке. */
internal enum class SettingsTvPicker(val titleRes: StringResource) {
    INTERFACE_MODE(Res.string.settings_tab_interface),
    INTERFACE_LANGUAGE(Res.string.settings_interface_language_title),
    CONTENT_LANGUAGE(Res.string.settings_content_language_title),
    THEME(Res.string.settings_tab_theme),
    BACKGROUND(Res.string.settings_tab_background),
    NAV_TRANSITION(Res.string.settings_nav_transition_title),
    NEW_EPISODES_SOURCES(Res.string.settings_new_episodes_sources_title),
    LIBRARY_TAB_ORDER(Res.string.settings_library_tabs_order),
    HOME_BLOCKS(Res.string.settings_home_blocks_title),
    DETAILS_SECTIONS(Res.string.settings_details_sections_title),
    SUBTITLE_COLOR(Res.string.settings_subtitle_color_title),
    SUBTITLE_BACKGROUND(Res.string.settings_tab_background),
    SUBTITLE_EDGE(Res.string.settings_subtitle_edge_title),
    TORRENT_SORT(Res.string.settings_torrent_sort_title),
}
