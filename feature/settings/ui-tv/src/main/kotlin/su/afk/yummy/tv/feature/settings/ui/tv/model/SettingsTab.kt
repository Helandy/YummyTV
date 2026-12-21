package su.afk.yummy.tv.feature.settings.ui.tv.model

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_category_api
import su.afk.yummy.tv.feature.settings.resources.settings_category_appearance
import su.afk.yummy.tv.feature.settings.resources.settings_category_general
import su.afk.yummy.tv.feature.settings.resources.settings_category_playback
import su.afk.yummy.tv.feature.settings.resources.settings_category_player
import su.afk.yummy.tv.feature.settings.resources.settings_category_storage
import su.afk.yummy.tv.feature.settings.resources.settings_category_subtitles
import su.afk.yummy.tv.feature.settings.resources.settings_category_torrent
import su.afk.yummy.tv.feature.settings.resources.settings_category_watch_progress
import su.afk.yummy.tv.feature.settings.resources.settings_section_about
/** Категории ТВ-настроек в левом списке; совпадают с мобильными плюс «О приложении». */
internal enum class SettingsTab(val labelRes: StringResource) {
    GENERAL(Res.string.settings_category_general),
    APPEARANCE(Res.string.settings_category_appearance),
    PLAYER(Res.string.settings_category_player),
    PLAYBACK(Res.string.settings_category_playback),
    WATCH_PROGRESS(Res.string.settings_category_watch_progress),
    SUBTITLES(Res.string.settings_category_subtitles),
    STORAGE(Res.string.settings_category_storage),
    TORRENT(Res.string.settings_category_torrent),
    API(Res.string.settings_category_api),
    ABOUT(Res.string.settings_section_about),
}
