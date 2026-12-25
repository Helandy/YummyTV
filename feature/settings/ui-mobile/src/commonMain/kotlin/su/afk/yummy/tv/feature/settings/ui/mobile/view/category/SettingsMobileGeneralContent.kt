package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.hint
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.label
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileActionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileNavigationRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_app_logs_recording_label
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_label
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_interface_type
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_login_on_tv
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_login_on_tv_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_section_devices
import su.afk.yummy.tv.feature.settings.resources.settings_onboarding_reset
import su.afk.yummy.tv.feature.settings.resources.settings_onboarding_reset_done
import su.afk.yummy.tv.feature.settings.resources.settings_onboarding_reset_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_diagnostics_overlay_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_player_diagnostics_overlay_label
import su.afk.yummy.tv.feature.settings.resources.settings_save_last_search_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_save_last_search_label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

@Composable
internal fun SettingsMobileGeneralContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onPickerRequested: (SettingsMobilePicker) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_interface_type),
                value = state.interfaceMode.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.INTERFACE_MODE) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_interface_language_title),
                value = state.interfaceLanguage.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.INTERFACE_LANGUAGE) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_content_language_title),
                value = state.contentLanguage.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.CONTENT_LANGUAGE) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_save_last_search_label),
                hint = if (state.saveLastSearchEnabled) {
                    stringResource(Res.string.settings_save_last_search_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.saveLastSearchEnabled,
                onClick = { onEvent(SettingsState.Event.SaveLastSearchToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_beta_updates_label),
                hint = if (state.betaUpdatesEnabled) {
                    stringResource(Res.string.settings_beta_updates_enabled)
                } else {
                    stringResource(Res.string.settings_beta_updates_disabled)
                },
                enabled = state.betaUpdatesEnabled,
                onClick = { onEvent(SettingsState.Event.BetaUpdatesToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_app_logs_recording_label),
                hint = if (state.appLogRecordingEnabled) {
                    stringResource(Res.string.settings_app_logs_recording_enabled)
                } else {
                    stringResource(Res.string.settings_app_logs_recording_disabled)
                },
                enabled = state.appLogRecordingEnabled,
                onClick = { onEvent(SettingsState.Event.AppLogRecordingToggled) },
            )
            if (state.appLogRecordingEnabled) {
                SettingsMobileToggleRow(
                    label = stringResource(Res.string.settings_player_diagnostics_overlay_label),
                    hint = if (state.playerDiagnosticsOverlayEnabled) {
                        stringResource(Res.string.settings_player_diagnostics_overlay_enabled)
                    } else {
                        stringResource(Res.string.settings_disabled)
                    },
                    enabled = state.playerDiagnosticsOverlayEnabled,
                    onClick = { onEvent(SettingsState.Event.PlayerDiagnosticsOverlayToggled) },
                )
            }
            SettingsMobileActionRow(
                label = stringResource(Res.string.settings_onboarding_reset),
                hint = stringResource(
                    if (state.onboardingResetAvailable) {
                        Res.string.settings_onboarding_reset_hint
                    } else {
                        Res.string.settings_onboarding_reset_done
                    },
                ),
                enabled = state.onboardingResetAvailable,
                onClick = { onEvent(SettingsState.Event.OnboardingReset) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_mobile_section_devices)) {
            SettingsMobileNavigationRow(
                label = stringResource(Res.string.settings_mobile_login_on_tv),
                hint = stringResource(Res.string.settings_mobile_login_on_tv_hint),
                onClick = { onEvent(SettingsState.Event.LoginOnTvSelected) },
            )
        }
    }
}
