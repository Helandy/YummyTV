package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.ui.tv.BuildConfig
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.toNextEpisodeSwitchDelayText
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_auto_play_next_episode_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_label
import su.afk.yummy.tv.feature.settings.resources.settings_controls_auto_hide_label
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_movy_hint
import su.afk.yummy.tv.feature.settings.resources.settings_movy_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_seconds
import su.afk.yummy.tv.feature.settings.resources.settings_show_opening_on_timeline_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_show_opening_on_timeline_label
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSliderRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.ToggleRow

@Composable
internal fun SettingsTvPlaybackContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    ToggleRow(
        label = stringResource(Res.string.settings_auto_skip_label),
        hint = if (state.autoSkipOpeningsEndings) {
            stringResource(Res.string.settings_auto_skip_enabled)
        } else {
            stringResource(Res.string.settings_disabled)
        },
        enabled = state.autoSkipOpeningsEndings,
        onClick = { onEvent(SettingsState.Event.AutoSkipOpeningsEndingsToggled) },
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_auto_skip_delay_label),
        valueText = stringResource(
            Res.string.settings_next_episode_switch_delay_seconds,
            state.autoSkipDelaySeconds,
        ),
        value = state.autoSkipDelaySeconds,
        valueRange = 1..15,
        enabled = state.autoSkipOpeningsEndings,
        onValueChange = {
            onEvent(SettingsState.Event.AutoSkipDelayChanged(it))
        },
    )
    SettingsDivider()
    if (BuildConfig.HAS_MOVY) {
        ToggleRow(
            label = stringResource(Res.string.settings_movy_label),
            hint = stringResource(Res.string.settings_movy_hint),
            enabled = state.movyEnabled,
            onClick = { onEvent(SettingsState.Event.MovyToggled) },
            modifier = Modifier.testTag("settings_movy"),
        )
        SettingsDivider()
    }
    ToggleRow(
        label = stringResource(Res.string.settings_show_opening_on_timeline_label),
        hint = if (state.showOpeningOnTimeline) {
            stringResource(Res.string.settings_show_opening_on_timeline_enabled)
        } else {
            stringResource(Res.string.settings_disabled)
        },
        enabled = state.showOpeningOnTimeline,
        onClick = { onEvent(SettingsState.Event.ShowOpeningOnTimelineToggled) },
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_auto_play_next_episode_label),
        enabled = state.autoPlayNextEpisode,
        onClick = {
            onEvent(SettingsState.Event.AutoPlayNextEpisodeToggled)
        },
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_next_episode_switch_delay_label),
        valueText = state.nextEpisodeSwitchDelaySeconds.toNextEpisodeSwitchDelayText(),
        value = state.nextEpisodeSwitchDelaySeconds,
        valueRange = 0..30,
        enabled = state.autoPlayNextEpisode,
        onValueChange = {
            onEvent(SettingsState.Event.NextEpisodeSwitchDelayChanged(it))
        },
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_controls_auto_hide_label),
        valueText = stringResource(
            Res.string.settings_next_episode_switch_delay_seconds,
            state.playerControlsAutoHideSeconds,
        ),
        value = state.playerControlsAutoHideSeconds.toControlsAutoHideSlider(),
        valueRange = 1..if (BuildConfig.DEBUG) CONTROLS_AUTO_HIDE_DEBUG_STEP else CONTROLS_AUTO_HIDE_MAX_STEP,
        enabled = true,
        onValueChange = {
            onEvent(SettingsState.Event.PlayerControlsAutoHideChanged(it.fromControlsAutoHideSlider()))
        },
    )
}

// В debug у слайдера есть лишний последний пункт, который означает 30000 с.
private const val DEBUG_CONTROLS_AUTO_HIDE_SECONDS = 30000
private const val CONTROLS_AUTO_HIDE_MAX_STEP = 10
private const val CONTROLS_AUTO_HIDE_DEBUG_STEP = CONTROLS_AUTO_HIDE_MAX_STEP + 1

private fun Int.toControlsAutoHideSlider(): Int =
    if (this >= DEBUG_CONTROLS_AUTO_HIDE_SECONDS) CONTROLS_AUTO_HIDE_DEBUG_STEP else coerceAtMost(CONTROLS_AUTO_HIDE_MAX_STEP)

private fun Int.fromControlsAutoHideSlider(): Int =
    if (this >= CONTROLS_AUTO_HIDE_DEBUG_STEP) DEBUG_CONTROLS_AUTO_HIDE_SECONDS else this
