package su.afk.yummy.tv.feature.settings.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.mobile.utils.hint
import su.afk.yummy.tv.feature.settings.mobile.utils.label
import su.afk.yummy.tv.feature.settings.mobile.view.SettingsMobileActionRow
import su.afk.yummy.tv.feature.settings.mobile.view.SettingsMobileNavigationRow
import su.afk.yummy.tv.feature.settings.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.presentation.R
import su.afk.yummy.tv.feature.settings.common.utils.hint
import su.afk.yummy.tv.feature.settings.common.utils.label

@Composable
internal fun SettingsMobileGeneralContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onPickerRequested: (SettingsMobilePicker) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            SettingsMobileOptionRow(
                label = stringResource(R.string.settings_interface_type),
                value = state.interfaceMode.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.INTERFACE_MODE) },
            )
            SettingsMobileOptionRow(
                label = stringResource(R.string.settings_interface_language_title),
                value = state.interfaceLanguage.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.INTERFACE_LANGUAGE) },
            )
            SettingsMobileOptionRow(
                label = stringResource(R.string.settings_content_language_title),
                value = state.contentLanguage.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.CONTENT_LANGUAGE) },
            )
            SettingsMobileToggleRow(
                label = stringResource(R.string.settings_save_last_search_label),
                hint = if (state.saveLastSearchEnabled) {
                    stringResource(R.string.settings_save_last_search_enabled)
                } else {
                    stringResource(R.string.settings_disabled)
                },
                enabled = state.saveLastSearchEnabled,
                onClick = { onEvent(SettingsState.Event.SaveLastSearchToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(R.string.settings_beta_updates_label),
                hint = if (state.betaUpdatesEnabled) {
                    stringResource(R.string.settings_beta_updates_enabled)
                } else {
                    stringResource(R.string.settings_beta_updates_disabled)
                },
                enabled = state.betaUpdatesEnabled,
                onClick = { onEvent(SettingsState.Event.BetaUpdatesToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(R.string.settings_app_logs_recording_label),
                hint = if (state.appLogRecordingEnabled) {
                    stringResource(R.string.settings_app_logs_recording_enabled)
                } else {
                    stringResource(R.string.settings_app_logs_recording_disabled)
                },
                enabled = state.appLogRecordingEnabled,
                onClick = { onEvent(SettingsState.Event.AppLogRecordingToggled) },
            )
            if (state.appLogRecordingEnabled) {
                SettingsMobileToggleRow(
                    label = stringResource(R.string.settings_player_diagnostics_overlay_label),
                    hint = if (state.playerDiagnosticsOverlayEnabled) {
                        stringResource(R.string.settings_player_diagnostics_overlay_enabled)
                    } else {
                        stringResource(R.string.settings_disabled)
                    },
                    enabled = state.playerDiagnosticsOverlayEnabled,
                    onClick = { onEvent(SettingsState.Event.PlayerDiagnosticsOverlayToggled) },
                )
            }
            SettingsMobileActionRow(
                label = stringResource(R.string.settings_onboarding_reset),
                hint = stringResource(
                    if (state.onboardingResetAvailable) {
                        R.string.settings_onboarding_reset_hint
                    } else {
                        R.string.settings_onboarding_reset_done
                    },
                ),
                enabled = state.onboardingResetAvailable,
                onClick = { onEvent(SettingsState.Event.OnboardingReset) },
            )
        }
        SettingsMobileSection(title = stringResource(R.string.settings_mobile_section_devices)) {
            SettingsMobileNavigationRow(
                label = stringResource(R.string.settings_mobile_login_on_tv),
                hint = stringResource(R.string.settings_mobile_login_on_tv_hint),
                onClick = { onEvent(SettingsState.Event.LoginOnTvSelected) },
            )
        }
    }
}
