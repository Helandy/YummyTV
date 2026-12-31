package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.detailsText
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.videoQualitySliderEntries
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.hint
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.icon
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.label
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileActionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSliderRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_adaptive_video_quality_hint
import su.afk.yummy.tv.feature.settings.resources.settings_adaptive_video_quality_title
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_advanced_volume_label
import su.afk.yummy.tv.feature.settings.resources.settings_browser_user_agent_title
import su.afk.yummy.tv.feature.settings.resources.settings_disable_video_enhancement_on_1080p_hint
import su.afk.yummy.tv.feature.settings.resources.settings_disable_video_enhancement_on_1080p_title
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_keep_video_enhancement_on_drops_hint
import su.afk.yummy.tv.feature.settings.resources.settings_keep_video_enhancement_on_drops_title
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_section_player_advanced
import su.afk.yummy.tv.feature.settings.resources.settings_picture_in_picture_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_picture_in_picture_label
import su.afk.yummy.tv.feature.settings.resources.settings_player_buffer_title
import su.afk.yummy.tv.feature.settings.resources.settings_player_gesture_tutorial_reset
import su.afk.yummy.tv.feature.settings.resources.settings_player_gesture_tutorial_reset_done
import su.afk.yummy.tv.feature.settings.resources.settings_player_gesture_tutorial_reset_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_title
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_title
import su.afk.yummy.tv.feature.settings.resources.settings_section_video
import su.afk.yummy.tv.feature.settings.resources.settings_tv_section_sound
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_hint
import su.afk.yummy.tv.feature.settings.resources.settings_video_enhancement_label
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_volume_stabilization_label
@Composable
internal fun SettingsMobilePlayerContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onPickerRequested: (SettingsMobilePicker) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_adaptive_video_quality_title),
                hint = stringResource(Res.string.settings_adaptive_video_quality_hint),
                enabled = state.adaptiveVideoQualityEnabled,
                onClick = { onEvent(SettingsState.Event.AdaptiveVideoQualityToggled) },
            )
            val videoQualityIndex = videoQualitySliderEntries
                .indexOf(state.preferredVideoQuality).coerceAtLeast(0)
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_preferred_video_quality_title),
                valueLabel = { videoQualitySliderEntries[it].label() },
                value = videoQualityIndex,
                valueRange = 0..videoQualitySliderEntries.lastIndex,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.PreferredVideoQualitySelected(
                            videoQualitySliderEntries[it],
                        ),
                    )
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_player_buffer_title),
                valueLabel = { PlayerBufferProfile.entries[it].detailsText() },
                value = PlayerBufferProfile.entries.indexOf(state.playerBufferProfile)
                    .coerceAtLeast(0),
                valueRange = 0..PlayerBufferProfile.entries.lastIndex,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.PlayerBufferProfileSelected(
                            PlayerBufferProfile.entries[it],
                        ),
                    )
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_browser_user_agent_title),
                valueLabel = { BrowserUserAgentProfile.entries[it].label() },
                value = BrowserUserAgentProfile.entries.indexOf(state.browserUserAgentProfile)
                    .coerceAtLeast(0),
                valueRange = 0..BrowserUserAgentProfile.entries.lastIndex,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.BrowserUserAgentProfileSelected(
                            BrowserUserAgentProfile.entries[it],
                        ),
                    )
                },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_player_orientation_title),
                value = state.playerOrientationMode.label(),
                valueIcon = state.playerOrientationMode.icon(),
                hint = state.playerOrientationMode.hint(),
                onClick = { onPickerRequested(SettingsMobilePicker.PLAYER_ORIENTATION) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_tv_section_sound)) {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_advanced_volume_label),
                hint = if (state.advancedPlayerVolumeEnabled) {
                    stringResource(Res.string.settings_advanced_volume_enabled)
                } else {
                    stringResource(Res.string.settings_advanced_volume_disabled)
                },
                enabled = state.advancedPlayerVolumeEnabled,
                onClick = { onEvent(SettingsState.Event.AdvancedPlayerVolumeToggled) },
            )
            if (state.volumeStabilizationSupported) {
                SettingsMobileToggleRow(
                    label = stringResource(Res.string.settings_volume_stabilization_label),
                    hint = if (state.volumeStabilizationEnabled) {
                        stringResource(Res.string.settings_volume_stabilization_enabled)
                    } else {
                        stringResource(Res.string.settings_volume_stabilization_disabled)
                    },
                    enabled = state.volumeStabilizationEnabled,
                    onClick = { onEvent(SettingsState.Event.VolumeStabilizationToggled) },
                )
            }
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_video)) {
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_video_enhancement_label),
                valueLabel = { VideoEnhancementMode.entries[it].label() },
                hint = stringResource(Res.string.settings_video_enhancement_hint),
                value = VideoEnhancementMode.entries.indexOf(state.videoEnhancementMode).coerceAtLeast(0),
                valueRange = 0..VideoEnhancementMode.entries.lastIndex,
                enabled = true,
                onValueCommitted = {
                    onEvent(SettingsState.Event.VideoEnhancementModeSelected(VideoEnhancementMode.entries[it]))
                },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_disable_video_enhancement_on_1080p_title),
                hint = stringResource(Res.string.settings_disable_video_enhancement_on_1080p_hint),
                enabled = state.disableVideoEnhancementOn1080p,
                onClick = { onEvent(SettingsState.Event.DisableVideoEnhancementOn1080pToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_keep_video_enhancement_on_drops_title),
                hint = stringResource(Res.string.settings_keep_video_enhancement_on_drops_hint),
                enabled = state.keepVideoEnhancementOnFrameDrops,
                onClick = { onEvent(SettingsState.Event.KeepVideoEnhancementOnFrameDropsToggled) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_mobile_section_player_advanced)) {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_picture_in_picture_label),
                hint = if (state.pictureInPictureEnabled) {
                    stringResource(Res.string.settings_picture_in_picture_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.pictureInPictureEnabled,
                onClick = { onEvent(SettingsState.Event.PictureInPictureToggled) },
            )
            SettingsMobileActionRow(
                label = stringResource(Res.string.settings_player_gesture_tutorial_reset),
                hint = if (state.mobilePlayerGestureTutorialDismissed) {
                    stringResource(Res.string.settings_player_gesture_tutorial_reset_hint)
                } else {
                    stringResource(Res.string.settings_player_gesture_tutorial_reset_done)
                },
                enabled = state.mobilePlayerGestureTutorialDismissed,
                onClick = {
                    onEvent(SettingsState.Event.MobilePlayerGestureTutorialReset)
                },
            )
        }
    }
}
