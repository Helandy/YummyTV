package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_auto_play_next_episode_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_auto_skip_label
import su.afk.yummy.tv.feature.settings.resources.settings_controls_auto_hide_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_instant
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_label
import su.afk.yummy.tv.feature.settings.resources.settings_next_episode_switch_delay_seconds
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_1080
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_1440
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_2160
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_360
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_480
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_720
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_best
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_fallback_hint
import su.afk.yummy.tv.feature.settings.resources.settings_preferred_video_quality_title
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.desktopLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesktopPlaybackPreferencesCard(
    category: SettingsCategory,
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    SettingsCard(title = stringResource(category.desktopLabel())) {
        if (category == SettingsCategory.PLAYER) {
            Text(
                text = stringResource(Res.string.settings_preferred_video_quality_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PreferredVideoQuality.entries.forEach { quality ->
                    val label = when (quality) {
                        PreferredVideoQuality.BEST -> Res.string.settings_preferred_video_quality_best
                        PreferredVideoQuality.P2160 -> Res.string.settings_preferred_video_quality_2160
                        PreferredVideoQuality.P1440 -> Res.string.settings_preferred_video_quality_1440
                        PreferredVideoQuality.P1080 -> Res.string.settings_preferred_video_quality_1080
                        PreferredVideoQuality.P720 -> Res.string.settings_preferred_video_quality_720
                        PreferredVideoQuality.P480 -> Res.string.settings_preferred_video_quality_480
                        PreferredVideoQuality.P360 -> Res.string.settings_preferred_video_quality_360
                    }
                    FilterChip(
                        selected = state.preferredVideoQuality == quality,
                        onClick = { onEvent(SettingsState.Event.PreferredVideoQualitySelected(quality)) },
                        label = { Text(stringResource(label)) },
                        modifier = Modifier.testTag("preferredQuality_${quality.name}"),
                    )
                }
            }
            Text(
                text = stringResource(Res.string.settings_preferred_video_quality_fallback_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SliderSettingRow(
                title = stringResource(Res.string.settings_controls_auto_hide_label),
                valueLabel = stringResource(
                    Res.string.settings_next_episode_switch_delay_seconds,
                    state.playerControlsAutoHideSeconds,
                ),
                value = state.playerControlsAutoHideSeconds.toFloat(),
                valueRange = 2f..15f,
                steps = 12,
                tag = "controlsAutoHideSlider",
                onValueChange = { onEvent(SettingsState.Event.PlayerControlsAutoHideChanged(it.roundToInt())) },
            )
        }
        if (category == SettingsCategory.PLAYBACK) {
            PreferenceSwitch(
                tag = "autoPlayNextEpisode",
                label = Res.string.settings_auto_play_next_episode_label,
                checked = state.autoPlayNextEpisode,
            ) {
                onEvent(SettingsState.Event.AutoPlayNextEpisodeToggled)
            }
            SliderSettingRow(
                title = stringResource(Res.string.settings_next_episode_switch_delay_label),
                valueLabel = if (state.nextEpisodeSwitchDelaySeconds == 0) {
                    stringResource(Res.string.settings_next_episode_switch_delay_instant)
                } else {
                    stringResource(
                        Res.string.settings_next_episode_switch_delay_seconds,
                        state.nextEpisodeSwitchDelaySeconds,
                    )
                },
                value = state.nextEpisodeSwitchDelaySeconds.toFloat(),
                valueRange = 0f..30f,
                steps = 29,
                tag = "nextEpisodeDelaySlider",
                onValueChange = { onEvent(SettingsState.Event.NextEpisodeSwitchDelayChanged(it.roundToInt())) },
            )
            PreferenceSwitch(
                tag = "autoSkipOpeningsEndings",
                label = Res.string.settings_auto_skip_label,
                checked = state.autoSkipOpeningsEndings,
            ) {
                onEvent(SettingsState.Event.AutoSkipOpeningsEndingsToggled)
            }
            SliderSettingRow(
                title = stringResource(Res.string.settings_auto_skip_delay_label),
                valueLabel = stringResource(
                    Res.string.settings_next_episode_switch_delay_seconds,
                    state.autoSkipDelaySeconds,
                ),
                value = state.autoSkipDelaySeconds.toFloat(),
                valueRange = 0f..15f,
                steps = 14,
                tag = "autoSkipDelaySlider",
                onValueChange = { onEvent(SettingsState.Event.AutoSkipDelayChanged(it.roundToInt())) },
            )
        }
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.testTag(tag),
        )
    }
}
