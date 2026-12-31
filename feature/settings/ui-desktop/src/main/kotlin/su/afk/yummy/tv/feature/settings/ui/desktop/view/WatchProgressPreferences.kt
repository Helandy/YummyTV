package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_suggest_next_episode_on_watched_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_long_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_medium_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_short_label

@Composable
internal fun WatchProgressPreferences(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val thresholds = state.watchedThresholds
    PreferenceSwitch(
        "suggestNext",
        Res.string.settings_suggest_next_episode_on_watched_label,
        state.suggestNextEpisodeOnWatched,
    ) {
        onEvent(SettingsState.Event.SuggestNextEpisodeOnWatchedToggled)
    }
    ThresholdMinutes(
        "short",
        Res.string.settings_watched_short_label,
        thresholds.shortMinutes,
        WatchedThresholds.SHORT_MINUTES_RANGE,
    ) {
        onEvent(SettingsState.Event.WatchedThresholdsChanged(thresholds.copy(shortMinutes = it)))
    }
    ThresholdMinutes(
        "medium",
        Res.string.settings_watched_medium_label,
        thresholds.mediumMinutes,
        WatchedThresholds.MEDIUM_MINUTES_RANGE,
    ) {
        onEvent(SettingsState.Event.WatchedThresholdsChanged(thresholds.copy(mediumMinutes = it)))
    }
    ThresholdMinutes(
        "long",
        Res.string.settings_watched_long_label,
        thresholds.longMinutes,
        WatchedThresholds.LONG_MINUTES_RANGE,
    ) {
        onEvent(SettingsState.Event.WatchedThresholdsChanged(thresholds.copy(longMinutes = it)))
    }
}
