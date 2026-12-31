package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_button_hint
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_hint
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_hint
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_title
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_guest_transfer_hint
import su.afk.yummy.tv.feature.settings.resources.settings_guest_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_list_transfer_hint
import su.afk.yummy.tv.feature.settings.resources.settings_list_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_poster_cache_size_title
import su.afk.yummy.tv.feature.settings.resources.settings_section_anime_list
import su.afk.yummy.tv.feature.settings.resources.settings_section_downloads
import su.afk.yummy.tv.feature.settings.resources.settings_video_download_wifi_only_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_video_download_wifi_only_label
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_auto_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_auto_label
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_directory
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_directory_hint
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_directory_not_selected
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.formatShortFileSize
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileNavigationRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
@Composable
internal fun SettingsMobileStorageContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onCacheStorageRequested: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection(title = stringResource(Res.string.settings_poster_cache_size_title)) {
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_cache_storage_title),
                value = formatShortFileSize(state.cacheStorageTotalBytes),
                hint = stringResource(Res.string.settings_cache_storage_button_hint),
                onClick = {
                    onEvent(SettingsState.Event.CacheStorageRefreshRequested)
                    onCacheStorageRequested()
                },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_clear_cache_title),
                value = "",
                hint = stringResource(Res.string.settings_clear_cache_hint),
                onClick = { onEvent(SettingsState.Event.ClearCacheRequested) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_downloads)) {
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_video_export_directory),
                value = state.videoExportDirectoryName
                    ?: stringResource(Res.string.settings_video_export_directory_not_selected),
                hint = stringResource(Res.string.settings_video_export_directory_hint),
                onClick = {
                    onEvent(SettingsState.Event.VideoExportDirectorySelected)
                },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_video_download_wifi_only_label),
                hint = if (state.videoDownloadWifiOnly) {
                    stringResource(Res.string.settings_video_download_wifi_only_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.videoDownloadWifiOnly,
                onClick = { onEvent(SettingsState.Event.VideoDownloadWifiOnlyToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_video_export_auto_label),
                hint = if (state.videoExportAutoEnabled) {
                    stringResource(Res.string.settings_video_export_auto_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.videoExportAutoEnabled,
                onClick = { onEvent(SettingsState.Event.VideoExportAutoToggled) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_anime_list)) {
            SettingsMobileNavigationRow(
                label = stringResource(Res.string.settings_list_transfer_title),
                hint = stringResource(Res.string.settings_list_transfer_hint),
                onClick = { onEvent(SettingsState.Event.ListTransferSelected) },
            )
            if (state.isYaniSignedIn) {
                SettingsMobileOptionRow(
                    label = stringResource(Res.string.settings_guest_transfer_title),
                    value = "",
                    hint = stringResource(Res.string.settings_guest_transfer_hint),
                    onClick = { onEvent(SettingsState.Event.GuestLibraryTransferSelected) },
                )
                SettingsMobileOptionRow(
                    label = stringResource(Res.string.settings_clear_guest_data_title),
                    value = "",
                    hint = stringResource(Res.string.settings_clear_guest_data_hint),
                    onClick = { onEvent(SettingsState.Event.ClearGuestDataRequested) },
                )
            }
        }
    }
}
