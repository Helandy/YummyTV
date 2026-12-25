package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.toNextEpisodeSwitchDelayText
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsBuildInfo
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.rememberIsDebugBuild
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSliderRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_auto_play_next_episode_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_label
import su.afk.yummy.tv.feature.settings.resources.settings_controls_auto_hide_label
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_hold_to_confirm_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_hold_to_confirm_label
import su.afk.yummy.tv.feature.settings.resources.settings_movy_hint
import su.afk.yummy.tv.feature.settings.resources.settings_movy_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_seconds
import su.afk.yummy.tv.feature.settings.resources.settings_show_opening_on_timeline_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_show_opening_on_timeline_label
@Composable
internal fun SettingsMobilePlaybackContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val isDebug = rememberIsDebugBuild()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_auto_skip_label),
                hint = if (state.autoSkipOpeningsEndings) {
                    stringResource(Res.string.settings_auto_skip_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.autoSkipOpeningsEndings,
                onClick = { onEvent(SettingsState.Event.AutoSkipOpeningsEndingsToggled) },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_auto_skip_delay_label),
                valueLabel = { stringResource(Res.string.settings_next_episode_switch_delay_seconds, it) },
                value = state.autoSkipDelaySeconds,
                valueRange = 1..15,
                enabled = state.autoSkipOpeningsEndings,
                onValueCommitted = {
                    onEvent(SettingsState.Event.AutoSkipDelayChanged(it))
                },
            )
            if (SettingsBuildInfo.HAS_MOVY) {
                SettingsMobileToggleRow(
                    label = stringResource(Res.string.settings_movy_label),
                    hint = stringResource(Res.string.settings_movy_hint),
                    enabled = state.movyEnabled,
                    onClick = { onEvent(SettingsState.Event.MovyToggled) },
                    modifier = Modifier.testTag("settings_movy"),
                )
            }
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_show_opening_on_timeline_label),
                hint = if (state.showOpeningOnTimeline) {
                    stringResource(Res.string.settings_show_opening_on_timeline_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.showOpeningOnTimeline,
                onClick = { onEvent(SettingsState.Event.ShowOpeningOnTimelineToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_auto_play_next_episode_label),
                enabled = state.autoPlayNextEpisode,
                onClick = { onEvent(SettingsState.Event.AutoPlayNextEpisodeToggled) },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_next_episode_switch_delay_label),
                valueLabel = { it.toNextEpisodeSwitchDelayText() },
                value = state.nextEpisodeSwitchDelaySeconds,
                valueRange = 0..30,
                enabled = state.autoPlayNextEpisode,
                onValueCommitted = {
                    onEvent(SettingsState.Event.NextEpisodeSwitchDelayChanged(it))
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_controls_auto_hide_label),
                valueLabel = {
                    stringResource(Res.string.settings_next_episode_switch_delay_seconds, it.fromControlsAutoHideSlider())
                },
                value = state.playerControlsAutoHideSeconds.toControlsAutoHideSlider(),
                valueRange = 1..if (isDebug) CONTROLS_AUTO_HIDE_DEBUG_STEP else CONTROLS_AUTO_HIDE_MAX_STEP,
                enabled = true,
                onValueCommitted = {
                    onEvent(SettingsState.Event.PlayerControlsAutoHideChanged(it.fromControlsAutoHideSlider()))
                },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_hold_to_confirm_label),
                hint = if (state.holdToConfirmEnabled) {
                    stringResource(Res.string.settings_hold_to_confirm_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.holdToConfirmEnabled,
                onClick = { onEvent(SettingsState.Event.HoldToConfirmToggled) },
            )
        }
    }
}

// В debug у слайдера есть лишний последний пункт, который означает 30000 с.
private const val DEBUG_CONTROLS_AUTO_HIDE_SECONDS = 30000
private const val CONTROLS_AUTO_HIDE_MAX_STEP = 10
private const val CONTROLS_AUTO_HIDE_DEBUG_STEP = CONTROLS_AUTO_HIDE_MAX_STEP + 1

private fun Int.toControlsAutoHideSlider(): Int =
    if (this >= DEBUG_CONTROLS_AUTO_HIDE_SECONDS) CONTROLS_AUTO_HIDE_DEBUG_STEP else coerceAtMost(CONTROLS_AUTO_HIDE_MAX_STEP)

private fun Int.fromControlsAutoHideSlider(): Int =
    if (this >= CONTROLS_AUTO_HIDE_DEBUG_STEP) DEBUG_CONTROLS_AUTO_HIDE_SECONDS else this
