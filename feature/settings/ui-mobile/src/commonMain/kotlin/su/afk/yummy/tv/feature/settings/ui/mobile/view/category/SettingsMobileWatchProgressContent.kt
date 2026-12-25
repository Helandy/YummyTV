package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSliderRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_auto_manage_library_lists_hint
import su.afk.yummy.tv.feature.settings.resources.settings_auto_manage_library_lists_label
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_suggest_next_episode_on_watched_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_suggest_next_episode_on_watched_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_long_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_medium_label
import su.afk.yummy.tv.feature.settings.resources.settings_watched_minutes_value
import su.afk.yummy.tv.feature.settings.resources.settings_watched_short_label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

@Composable
internal fun SettingsMobileWatchProgressContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_suggest_next_episode_on_watched_label),
                hint = if (state.suggestNextEpisodeOnWatched) {
                    stringResource(Res.string.settings_suggest_next_episode_on_watched_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.suggestNextEpisodeOnWatched,
                onClick = {
                    onEvent(SettingsState.Event.SuggestNextEpisodeOnWatchedToggled)
                },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_auto_manage_library_lists_label),
                hint = if (state.autoManageLibraryLists) {
                    stringResource(Res.string.settings_auto_manage_library_lists_hint)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.autoManageLibraryLists,
                onClick = {
                    onEvent(SettingsState.Event.AutoManageLibraryListsToggled)
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_watched_short_label),
                valueLabel = { stringResource(Res.string.settings_watched_minutes_value, it) },
                value = state.watchedThresholds.shortMinutes,
                valueRange = WatchedThresholds.SHORT_MINUTES_RANGE,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.WatchedThresholdsChanged(
                            state.watchedThresholds.copy(shortMinutes = it),
                        ),
                    )
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_watched_medium_label),
                valueLabel = { stringResource(Res.string.settings_watched_minutes_value, it) },
                value = state.watchedThresholds.mediumMinutes,
                valueRange = WatchedThresholds.MEDIUM_MINUTES_RANGE,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.WatchedThresholdsChanged(
                            state.watchedThresholds.copy(mediumMinutes = it),
                        ),
                    )
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_watched_long_label),
                valueLabel = { stringResource(Res.string.settings_watched_minutes_value, it) },
                value = state.watchedThresholds.longMinutes,
                valueRange = WatchedThresholds.LONG_MINUTES_RANGE,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.WatchedThresholdsChanged(
                            state.watchedThresholds.copy(longMinutes = it),
                        ),
                    )
                },
            )
        }
    }
}
