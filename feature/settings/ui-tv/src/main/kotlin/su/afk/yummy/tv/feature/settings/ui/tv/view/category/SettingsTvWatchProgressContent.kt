package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.feature.settings.SettingsState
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
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSliderRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.ToggleRow
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

@Composable
internal fun SettingsTvWatchProgressContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    ToggleRow(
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
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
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
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_watched_short_label),
        valueText = stringResource(
            Res.string.settings_watched_minutes_value,
            state.watchedThresholds.shortMinutes,
        ),
        value = state.watchedThresholds.shortMinutes,
        valueRange = WatchedThresholds.SHORT_MINUTES_RANGE,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.WatchedThresholdsChanged(
                    state.watchedThresholds.copy(shortMinutes = it),
                ),
            )
        },
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_watched_medium_label),
        valueText = stringResource(
            Res.string.settings_watched_minutes_value,
            state.watchedThresholds.mediumMinutes,
        ),
        value = state.watchedThresholds.mediumMinutes,
        valueRange = WatchedThresholds.MEDIUM_MINUTES_RANGE,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.WatchedThresholdsChanged(
                    state.watchedThresholds.copy(mediumMinutes = it),
                ),
            )
        },
    )
    SettingsDivider()
    SettingsSliderRow(
        label = stringResource(Res.string.settings_watched_long_label),
        valueText = stringResource(
            Res.string.settings_watched_minutes_value,
            state.watchedThresholds.longMinutes,
        ),
        value = state.watchedThresholds.longMinutes,
        valueRange = WatchedThresholds.LONG_MINUTES_RANGE,
        enabled = true,
        onValueChange = {
            onEvent(
                SettingsState.Event.WatchedThresholdsChanged(
                    state.watchedThresholds.copy(longMinutes = it),
                ),
            )
        },
    )
}
