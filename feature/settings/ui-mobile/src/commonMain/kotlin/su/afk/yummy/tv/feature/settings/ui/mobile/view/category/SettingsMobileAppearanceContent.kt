package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.enabledHint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.icon
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.newEpisodesSourcesValue
import su.afk.yummy.tv.feature.settings.ui.common.android.view.rememberSeasonalThemePicker
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.label
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileIconChoice
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileIconChoiceRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileNavigationRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_hint
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_hint
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_continue_watching_card_size_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order_hint
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_title
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_poster_size
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_section_library
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_title
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_section
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_section_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_title
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations
import su.afk.yummy.tv.feature.settings.resources.settings_section_general_appearance
import su.afk.yummy.tv.feature.settings.resources.settings_section_new_episodes
import su.afk.yummy.tv.feature.settings.resources.settings_section_posters
import su.afk.yummy.tv.feature.settings.resources.settings_section_sections_order
import su.afk.yummy.tv.feature.settings.resources.settings_show_catalog_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_show_episode_flags
import su.afk.yummy.tv.feature.settings.resources.settings_show_library_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_tab_background
import su.afk.yummy.tv.feature.settings.resources.settings_tab_theme
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_title
@Composable
internal fun SettingsMobileAppearanceContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onPickerRequested: (SettingsMobilePicker) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection(title = stringResource(Res.string.settings_section_general_appearance)) {
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_tab_theme),
                value = state.appTheme.label(),
                hint = state.appTheme.hint(),
                onClick = { onPickerRequested(SettingsMobilePicker.THEME) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_tab_background),
                value = state.backgroundStyle.label(),
                hint = state.backgroundStyle.hint(),
                onClick = { onPickerRequested(SettingsMobilePicker.BACKGROUND) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_nav_transition_title),
                value = state.navTransitionStyle.label(),
                hint = state.navTransitionStyle.hint(),
                onClick = { onPickerRequested(SettingsMobilePicker.NAV_TRANSITION) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_mobile_navigation_bar_title),
                value = state.mobileNavigationBarStyle.label(),
                onClick = { onPickerRequested(SettingsMobilePicker.MOBILE_NAVIGATION_BAR) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_seasonal_decorations),
                hint = if (state.seasonalDecorationsEnabled) {
                    state.seasonalTheme.enabledHint()
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.seasonalDecorationsEnabled,
                onClick = { onEvent(SettingsState.Event.SeasonalDecorationsToggled) },
                onLongClick = rememberSeasonalThemePicker(state.seasonalThemeOverride, onEvent),
                modifier = Modifier.testTag("settings_seasonal_decorations"),
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_posters)) {
            SettingsMobileIconChoiceRow(
                label = stringResource(Res.string.settings_mobile_poster_size),
                hint = "",
                choices = PosterCardSize.entries.map { SettingsMobileIconChoice(it, it.icon(), it.label()) },
                selected = state.posterCardSize,
                onSelected = { onEvent(SettingsState.Event.PosterCardSizeSelected(it)) },
            )
            SettingsMobileIconChoiceRow(
                label = stringResource(Res.string.settings_title_card_layout_title),
                hint = state.titleCardLayout.hint(),
                choices = TitleCardLayout.entries.map { SettingsMobileIconChoice(it, it.icon(), it.label()) },
                selected = state.titleCardLayout,
                onSelected = { onEvent(SettingsState.Event.TitleCardLayoutSelected(it)) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_show_catalog_title_year),
                enabled = state.showCatalogTitleYear,
                onClick = { onEvent(SettingsState.Event.ShowCatalogTitleYearToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_show_episode_flags),
                enabled = state.showEpisodeFlags,
                onClick = { onEvent(SettingsState.Event.ShowEpisodeFlagsToggled) },
            )
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_show_library_title_year),
                enabled = state.showLibraryTitleYear,
                onClick = { onEvent(SettingsState.Event.ShowLibraryTitleYearToggled) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_mobile_section_library)) {
            SettingsMobileIconChoiceRow(
                label = stringResource(Res.string.settings_library_continue_watching_card_size_title),
                hint = "",
                choices = LibraryContinueWatchingCardSize.entries.map {
                    SettingsMobileIconChoice(it, it.icon(), it.label())
                },
                selected = state.libraryContinueWatchingCardSize,
                onSelected = { onEvent(SettingsState.Event.LibraryContinueWatchingCardSizeSelected(it)) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_sections_order)) {
            SettingsMobileNavigationRow(
                label = stringResource(Res.string.settings_library_tabs_order),
                hint = stringResource(Res.string.settings_library_tabs_order_hint),
                onClick = { onEvent(SettingsState.Event.LibraryTabOrderSelected) },
            )
            SettingsMobileNavigationRow(
                label = stringResource(Res.string.settings_home_blocks_title),
                hint = stringResource(Res.string.settings_home_blocks_hint),
                onClick = { onEvent(SettingsState.Event.HomeBlocksSelected) },
            )
            SettingsMobileNavigationRow(
                label = stringResource(Res.string.settings_details_sections_title),
                hint = stringResource(Res.string.settings_details_sections_hint),
                onClick = { onEvent(SettingsState.Event.DetailsSectionsSelected) },
            )
        }
        SettingsMobileSection(title = stringResource(Res.string.settings_section_new_episodes)) {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_new_episodes_section),
                hint = if (state.newEpisodesSectionEnabled) {
                    stringResource(Res.string.settings_new_episodes_section_enabled)
                } else {
                    stringResource(Res.string.settings_disabled)
                },
                enabled = state.newEpisodesSectionEnabled,
                onClick = { onEvent(SettingsState.Event.NewEpisodesSectionToggled) },
            )
            // Список источников без включённого блока ни на что не влияет.
            if (state.newEpisodesSectionEnabled) {
                SettingsMobileOptionRow(
                    label = stringResource(Res.string.settings_new_episodes_sources_title),
                    value = state.newEpisodesSources.newEpisodesSourcesValue(),
                    onClick = { onPickerRequested(SettingsMobilePicker.NEW_EPISODES_SOURCES) },
                )
            }
        }
    }
}
