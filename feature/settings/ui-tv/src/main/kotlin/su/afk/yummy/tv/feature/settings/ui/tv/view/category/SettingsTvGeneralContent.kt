package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.tv.model.SettingsTvPicker
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_label
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_label
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_player_diagnostics_overlay_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_player_diagnostics_overlay_label
import su.afk.yummy.tv.feature.settings.resources.settings_preview_channel_add_hint
import su.afk.yummy.tv.feature.settings.resources.settings_preview_channel_added
import su.afk.yummy.tv.feature.settings.resources.settings_preview_channel_label
import su.afk.yummy.tv.feature.settings.resources.settings_save_last_search_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_save_last_search_label
import su.afk.yummy.tv.feature.settings.resources.settings_section_tv_home
import su.afk.yummy.tv.feature.settings.resources.settings_tv_viewer_picker_on_start
import su.afk.yummy.tv.feature.settings.resources.settings_watch_next_label
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsBlockGap
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSectionTitle
import su.afk.yummy.tv.feature.settings.ui.tv.view.ToggleRow

@Composable
internal fun SettingsTvGeneralContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
    pickerRow: SettingsTvPickerRow,
) {
    pickerRow(
        SettingsTvPicker.INTERFACE_MODE,
        Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    pickerRow(SettingsTvPicker.INTERFACE_LANGUAGE, Modifier)
    SettingsDivider()
    pickerRow(SettingsTvPicker.CONTENT_LANGUAGE, Modifier)
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_save_last_search_label),
        hint = if (state.saveLastSearchEnabled) {
            stringResource(Res.string.settings_save_last_search_enabled)
        } else {
            stringResource(Res.string.settings_disabled)
        },
        enabled = state.saveLastSearchEnabled,
        onClick = { onEvent(SettingsState.Event.SaveLastSearchToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_beta_updates_label),
        hint = if (state.betaUpdatesEnabled) {
            stringResource(Res.string.settings_beta_updates_enabled)
        } else {
            stringResource(Res.string.settings_beta_updates_disabled)
        },
        enabled = state.betaUpdatesEnabled,
        onClick = { onEvent(SettingsState.Event.BetaUpdatesToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_app_logs_recording_label),
        hint = if (state.appLogRecordingEnabled) {
            stringResource(Res.string.settings_app_logs_recording_enabled)
        } else {
            stringResource(Res.string.settings_app_logs_recording_disabled)
        },
        enabled = state.appLogRecordingEnabled,
        onClick = { onEvent(SettingsState.Event.AppLogRecordingToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    if (state.appLogRecordingEnabled) {
        SettingsDivider()
        ToggleRow(
            label = stringResource(Res.string.settings_player_diagnostics_overlay_label),
            hint = if (state.playerDiagnosticsOverlayEnabled) {
                stringResource(Res.string.settings_player_diagnostics_overlay_enabled)
            } else {
                stringResource(Res.string.settings_disabled)
            },
            enabled = state.playerDiagnosticsOverlayEnabled,
            onClick = { onEvent(SettingsState.Event.PlayerDiagnosticsOverlayToggled) },
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        )
    }
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_tv_home))
    ToggleRow(
        label = stringResource(Res.string.settings_preview_channel_label),
        hint = if (state.isPreviewChannelBrowsable) {
            stringResource(Res.string.settings_preview_channel_added)
        } else {
            stringResource(Res.string.settings_preview_channel_add_hint)
        },
        enabled = state.isPreviewChannelBrowsable,
        onClick = {
            if (!state.isPreviewChannelBrowsable) {
                onEvent(SettingsState.Event.RequestPreviewChannelBrowsable)
            }
        },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_tv_viewer_picker_on_start),
        enabled = state.tvViewerPickerOnStart,
        onClick = { onEvent(SettingsState.Event.TvViewerPickerOnStartToggled) },
        modifier = Modifier
            .testTag("settings_tv_viewer_picker_on_start")
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_watch_next_label),
        enabled = state.watchNextEnabled,
        onClick = { onEvent(SettingsState.Event.WatchNextToggled) },
    )
}
