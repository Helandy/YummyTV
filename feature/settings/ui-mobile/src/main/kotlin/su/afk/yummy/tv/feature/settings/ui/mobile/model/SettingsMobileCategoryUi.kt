package su.afk.yummy.tv.feature.settings.ui.mobile.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.icons.TorrentIcon
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_category_api
import su.afk.yummy.tv.feature.settings.resources.settings_category_appearance
import su.afk.yummy.tv.feature.settings.resources.settings_category_general
import su.afk.yummy.tv.feature.settings.resources.settings_category_notifications
import su.afk.yummy.tv.feature.settings.resources.settings_category_playback
import su.afk.yummy.tv.feature.settings.resources.settings_category_player
import su.afk.yummy.tv.feature.settings.resources.settings_category_storage
import su.afk.yummy.tv.feature.settings.resources.settings_category_subtitles
import su.afk.yummy.tv.feature.settings.resources.settings_category_torrent
import su.afk.yummy.tv.feature.settings.resources.settings_category_watch_progress
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_about_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_api_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_appearance_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_general_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_notifications_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_playback_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_player_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_storage_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_subtitles_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_torrent_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_category_watch_progress_hint
import su.afk.yummy.tv.feature.settings.resources.settings_section_about
internal val SettingsCategory.titleRes: StringResource
    get() = when (this) {
        SettingsCategory.GENERAL -> Res.string.settings_category_general
        SettingsCategory.APPEARANCE -> Res.string.settings_category_appearance
        SettingsCategory.PLAYER -> Res.string.settings_category_player
        SettingsCategory.PLAYBACK -> Res.string.settings_category_playback
        SettingsCategory.WATCH_PROGRESS -> Res.string.settings_category_watch_progress
        SettingsCategory.NOTIFICATIONS -> Res.string.settings_category_notifications
        SettingsCategory.SUBTITLES -> Res.string.settings_category_subtitles
        SettingsCategory.STORAGE -> Res.string.settings_category_storage
        SettingsCategory.TORRENT -> Res.string.settings_category_torrent
        SettingsCategory.API -> Res.string.settings_category_api
        SettingsCategory.ABOUT -> Res.string.settings_section_about
    }

internal val SettingsCategory.hintRes: StringResource
    get() = when (this) {
        SettingsCategory.GENERAL -> Res.string.settings_mobile_category_general_hint
        SettingsCategory.APPEARANCE -> Res.string.settings_mobile_category_appearance_hint
        SettingsCategory.PLAYER -> Res.string.settings_mobile_category_player_hint
        SettingsCategory.PLAYBACK -> Res.string.settings_mobile_category_playback_hint
        SettingsCategory.WATCH_PROGRESS -> Res.string.settings_mobile_category_watch_progress_hint
        SettingsCategory.NOTIFICATIONS -> Res.string.settings_mobile_category_notifications_hint
        SettingsCategory.SUBTITLES -> Res.string.settings_mobile_category_subtitles_hint
        SettingsCategory.STORAGE -> Res.string.settings_mobile_category_storage_hint
        SettingsCategory.TORRENT -> Res.string.settings_mobile_category_torrent_hint
        SettingsCategory.API -> Res.string.settings_mobile_category_api_hint
        SettingsCategory.ABOUT -> Res.string.settings_mobile_category_about_hint
    }

internal val SettingsCategory.icon: ImageVector
    get() = when (this) {
        SettingsCategory.GENERAL -> Icons.Outlined.Tune
        SettingsCategory.APPEARANCE -> Icons.Outlined.Palette
        SettingsCategory.PLAYER -> Icons.Outlined.PlayCircle
        SettingsCategory.PLAYBACK -> Icons.Outlined.SkipNext
        SettingsCategory.WATCH_PROGRESS -> Icons.Outlined.History
        SettingsCategory.NOTIFICATIONS -> Icons.Outlined.Notifications
        SettingsCategory.SUBTITLES -> Icons.Outlined.Subtitles
        SettingsCategory.STORAGE -> Icons.Outlined.Storage
        SettingsCategory.TORRENT -> TorrentIcon
        SettingsCategory.API -> Icons.Outlined.Key
        SettingsCategory.ABOUT -> Icons.Outlined.Info
    }
