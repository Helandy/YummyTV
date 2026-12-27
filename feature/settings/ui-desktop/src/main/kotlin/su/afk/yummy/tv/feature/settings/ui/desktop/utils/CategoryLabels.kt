package su.afk.yummy.tv.feature.settings.ui.desktop.utils

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res as SettingsRes
import su.afk.yummy.tv.feature.settings.resources.settings_category_api
import su.afk.yummy.tv.feature.settings.resources.settings_category_appearance
import su.afk.yummy.tv.feature.settings.resources.settings_category_general
import su.afk.yummy.tv.feature.settings.resources.settings_category_notifications
import su.afk.yummy.tv.feature.settings.resources.settings_category_playback
import su.afk.yummy.tv.feature.settings.resources.settings_category_player
import su.afk.yummy.tv.feature.settings.resources.settings_category_storage
import su.afk.yummy.tv.feature.settings.resources.settings_category_subtitles
import su.afk.yummy.tv.feature.settings.resources.settings_category_watch_progress
import su.afk.yummy.tv.feature.settings.resources.settings_section_about
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_title

internal fun SettingsCategory.desktopLabel(): StringResource = when (this) {
    SettingsCategory.GENERAL -> SettingsRes.string.settings_category_general
    SettingsCategory.APPEARANCE -> SettingsRes.string.settings_category_appearance
    SettingsCategory.STORAGE -> SettingsRes.string.settings_category_storage
    SettingsCategory.NOTIFICATIONS -> SettingsRes.string.settings_category_notifications
    SettingsCategory.TORRENT -> SettingsRes.string.settings_torrent_title
    SettingsCategory.API -> SettingsRes.string.settings_category_api
    SettingsCategory.ABOUT -> SettingsRes.string.settings_section_about
    SettingsCategory.PLAYER -> SettingsRes.string.settings_category_player
    SettingsCategory.PLAYBACK -> SettingsRes.string.settings_category_playback
    SettingsCategory.SUBTITLES -> SettingsRes.string.settings_category_subtitles
    SettingsCategory.WATCH_PROGRESS -> SettingsRes.string.settings_category_watch_progress
}

internal fun SettingsCategory.desktopIcon(): ImageVector = when (this) {
    SettingsCategory.GENERAL -> DesktopIcons.Settings
    SettingsCategory.APPEARANCE -> DesktopIcons.Palette
    SettingsCategory.STORAGE -> DesktopIcons.Storage
    SettingsCategory.NOTIFICATIONS -> DesktopIcons.Bell
    SettingsCategory.TORRENT -> DesktopIcons.Downloads
    SettingsCategory.API -> DesktopIcons.Code
    SettingsCategory.ABOUT -> DesktopIcons.Info
    SettingsCategory.PLAYER -> DesktopIcons.Player
    SettingsCategory.PLAYBACK -> DesktopIcons.Sliders
    SettingsCategory.SUBTITLES -> DesktopIcons.Article
    SettingsCategory.WATCH_PROGRESS -> DesktopIcons.History
}
