package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_adaptive_video_quality_hint
import su.afk.yummy.tv.feature.settings.resources.settings_adaptive_video_quality_title
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_label
import su.afk.yummy.tv.feature.settings.resources.settings_audio_focus_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_audio_focus_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_audio_focus_label
import su.afk.yummy.tv.feature.settings.resources.settings_browser_user_agent_title
import su.afk.yummy.tv.feature.settings.resources.settings_disable_video_enhancement_on_1080p_hint
import su.afk.yummy.tv.feature.settings.resources.settings_disable_video_enhancement_on_1080p_title
import su.afk.yummy.tv.feature.settings.resources.settings_keep_video_enhancement_on_drops_hint
import su.afk.yummy.tv.feature.settings.resources.settings_keep_video_enhancement_on_drops_title
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_section_player_advanced
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_title
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_title
import su.afk.yummy.tv.feature.settings.resources.settings_section_video
import su.afk.yummy.tv.feature.settings.resources.settings_tv_controls_tutorial_reset
import su.afk.yummy.tv.feature.settings.resources.settings_tv_controls_tutorial_reset_hint
import su.afk.yummy.tv.feature.settings.resources.settings_tv_section_sound
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_hint
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_label
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.detailsText
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.videoQualitySliderEntries
import su.afk.yummy.tv.feature.settings.ui.tv.model.SettingsTvPicker
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.DetailsButtonOrderResetRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsBlockGap
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSectionTitle
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSliderRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.ToggleRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.TvAudioFocusConfirmationDialog

@Composable
internal fun SettingsTvPlayerContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
    pickerRow: SettingsTvPickerRow,
) {
    ToggleRow(
        label = stringResource(Res.string.settings_adaptive_video_quality_title),
        hint = stringResource(Res.string.settings_adaptive_video_quality_hint),
        enabled = state.adaptiveVideoQualityEnabled,
        onClick = { onEvent(SettingsState.Event.AdaptiveVideoQualityToggled) },
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    val qualities = videoQualitySliderEntries
    val qualityIndex =
        qualities.indexOf(state.preferredVideoQuality).coerceAtLeast(0)
    SettingsSliderRow(
        label = stringResource(Res.string.settings_preferred_video_quality_title),
        valueText = qualities[qualityIndex].label(),
        value = qualityIndex,
        valueRange = 0..qualities.lastIndex,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.PreferredVideoQualitySelected(qualities[it]),
            )
        },
        modifier = Modifier
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    val profiles = PlayerBufferProfile.entries
    SettingsSliderRow(
        label = stringResource(Res.string.settings_player_buffer_title),
        valueText = state.playerBufferProfile.detailsText(),
        value = profiles.indexOf(state.playerBufferProfile).coerceAtLeast(0),
        valueRange = 0..profiles.lastIndex,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.PlayerBufferProfileSelected(profiles[it]),
            )
        },
        modifier = Modifier
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    val userAgents = BrowserUserAgentProfile.entries
    SettingsSliderRow(
        label = stringResource(Res.string.settings_browser_user_agent_title),
        valueText = state.browserUserAgentProfile.label(),
        value = userAgents.indexOf(state.browserUserAgentProfile).coerceAtLeast(0),
        valueRange = 0..userAgents.lastIndex,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.BrowserUserAgentProfileSelected(userAgents[it]),
            )
        },
        modifier = Modifier
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_tv_section_sound))
    ToggleRow(
        label = stringResource(Res.string.settings_advanced_volume_label),
        hint = if (state.advancedPlayerVolumeEnabled) {
            stringResource(Res.string.settings_advanced_volume_enabled)
        } else {
            stringResource(Res.string.settings_advanced_volume_disabled)
        },
        enabled = state.advancedPlayerVolumeEnabled,
        onClick = {
            onEvent(SettingsState.Event.AdvancedPlayerVolumeToggled)
        },
    )
    if (state.volumeStabilizationSupported) {
        SettingsDivider()
        ToggleRow(
            label = stringResource(Res.string.settings_volume_stabilization_label),
            hint = if (state.volumeStabilizationEnabled) {
                stringResource(Res.string.settings_volume_stabilization_enabled)
            } else {
                stringResource(Res.string.settings_volume_stabilization_disabled)
            },
            enabled = state.volumeStabilizationEnabled,
            onClick = {
                onEvent(SettingsState.Event.VolumeStabilizationToggled)
            },
        )
    }
    SettingsDivider()
    var audioFocusConfirmVisible by remember { mutableStateOf(false) }
    ToggleRow(
        label = stringResource(Res.string.settings_audio_focus_label),
        hint = if (state.audioFocusDisabled) {
            stringResource(Res.string.settings_audio_focus_enabled)
        } else {
            stringResource(Res.string.settings_audio_focus_disabled)
        },
        enabled = state.audioFocusDisabled,
        onClick = {
            if (state.audioFocusDisabled) {
                onEvent(SettingsState.Event.AudioFocusToggled)
            } else {
                audioFocusConfirmVisible = true
            }
        },
    )
    if (audioFocusConfirmVisible) {
        TvAudioFocusConfirmationDialog(
            onConfirm = {
                audioFocusConfirmVisible = false
                onEvent(SettingsState.Event.AudioFocusToggled)
            },
            onDismiss = { audioFocusConfirmVisible = false },
        )
    }
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_video))
    val enhancementModes = VideoEnhancementMode.entries
    SettingsSliderRow(
        label = stringResource(Res.string.settings_video_enhancement_label),
        valueText = state.videoEnhancementMode.label(),
        hint = stringResource(Res.string.settings_video_enhancement_hint),
        value = enhancementModes.indexOf(state.videoEnhancementMode).coerceAtLeast(0),
        valueRange = 0..enhancementModes.lastIndex,
        enabled = true,
        onValueChange = {
            onEvent(SettingsState.Event.VideoEnhancementModeSelected(enhancementModes[it]))
        },
        modifier = Modifier
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_disable_video_enhancement_on_1080p_title),
        hint = stringResource(Res.string.settings_disable_video_enhancement_on_1080p_hint),
        enabled = state.disableVideoEnhancementOn1080p,
        onClick = { onEvent(SettingsState.Event.DisableVideoEnhancementOn1080pToggled) },
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_keep_video_enhancement_on_drops_title),
        hint = stringResource(Res.string.settings_keep_video_enhancement_on_drops_hint),
        enabled = state.keepVideoEnhancementOnFrameDrops,
        onClick = { onEvent(SettingsState.Event.KeepVideoEnhancementOnFrameDropsToggled) },
    )
    if (state.tvPlayerControlsTutorialDismissed) {
        SettingsBlockGap()
        SettingsSectionTitle(text = stringResource(Res.string.settings_mobile_section_player_advanced))
        DetailsButtonOrderResetRow(
            label = stringResource(Res.string.settings_tv_controls_tutorial_reset),
            hint = stringResource(Res.string.settings_tv_controls_tutorial_reset_hint),
            onReset = {
                onEvent(SettingsState.Event.TvPlayerControlsTutorialReset)
            },
        )
    }
}
