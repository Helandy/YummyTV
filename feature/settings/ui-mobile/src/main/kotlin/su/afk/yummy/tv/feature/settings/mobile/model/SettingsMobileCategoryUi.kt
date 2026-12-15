package su.afk.yummy.tv.feature.settings.mobile.model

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
import su.afk.yummy.tv.core.designsystem.icons.TorrentIcon
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.presentation.R

@get:StringRes
internal val SettingsCategory.titleRes: Int
    get() = when (this) {
        SettingsCategory.GENERAL -> R.string.settings_category_general
        SettingsCategory.APPEARANCE -> R.string.settings_category_appearance
        SettingsCategory.PLAYER -> R.string.settings_category_player
        SettingsCategory.PLAYBACK -> R.string.settings_category_playback
        SettingsCategory.WATCH_PROGRESS -> R.string.settings_category_watch_progress
        SettingsCategory.NOTIFICATIONS -> R.string.settings_category_notifications
        SettingsCategory.SUBTITLES -> R.string.settings_category_subtitles
        SettingsCategory.STORAGE -> R.string.settings_category_storage
        SettingsCategory.TORRENT -> R.string.settings_category_torrent
        SettingsCategory.API -> R.string.settings_category_api
        SettingsCategory.ABOUT -> R.string.settings_section_about
    }

@get:StringRes
internal val SettingsCategory.hintRes: Int
    get() = when (this) {
        SettingsCategory.GENERAL -> R.string.settings_mobile_category_general_hint
        SettingsCategory.APPEARANCE -> R.string.settings_mobile_category_appearance_hint
        SettingsCategory.PLAYER -> R.string.settings_mobile_category_player_hint
        SettingsCategory.PLAYBACK -> R.string.settings_mobile_category_playback_hint
        SettingsCategory.WATCH_PROGRESS -> R.string.settings_mobile_category_watch_progress_hint
        SettingsCategory.NOTIFICATIONS -> R.string.settings_mobile_category_notifications_hint
        SettingsCategory.SUBTITLES -> R.string.settings_mobile_category_subtitles_hint
        SettingsCategory.STORAGE -> R.string.settings_mobile_category_storage_hint
        SettingsCategory.TORRENT -> R.string.settings_mobile_category_torrent_hint
        SettingsCategory.API -> R.string.settings_mobile_category_api_hint
        SettingsCategory.ABOUT -> R.string.settings_mobile_category_about_hint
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
