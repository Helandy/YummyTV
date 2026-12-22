package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.enabledHint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.icon
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.common.android.view.rememberSeasonalThemePicker
import su.afk.yummy.tv.feature.settings.ui.tv.model.SettingsTvPicker
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_disabled
import su.afk.yummy.tv.feature.settings.resources.settings_library_continue_watching_card_size_title
import su.afk.yummy.tv.feature.settings.resources.settings_minimal_details
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_section_library
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_section
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_section_enabled
import su.afk.yummy.tv.feature.settings.resources.settings_poster_size_title
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations
import su.afk.yummy.tv.feature.settings.resources.settings_section_general_appearance
import su.afk.yummy.tv.feature.settings.resources.settings_section_new_episodes
import su.afk.yummy.tv.feature.settings.resources.settings_section_posters
import su.afk.yummy.tv.feature.settings.resources.settings_section_sections_order
import su.afk.yummy.tv.feature.settings.resources.settings_show_catalog_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_show_episode_flags
import su.afk.yummy.tv.feature.settings.resources.settings_show_library_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_title_card_layout_title
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsBlockGap
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSectionTitle
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsTvIconChoice
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsTvIconChoiceRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.ToggleRow

@Composable
internal fun SettingsTvAppearanceContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
    pickerRow: SettingsTvPickerRow,
) {
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_general_appearance))
    pickerRow(
        SettingsTvPicker.THEME,
        Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    pickerRow(SettingsTvPicker.BACKGROUND, Modifier)
    SettingsDivider()
    pickerRow(SettingsTvPicker.NAV_TRANSITION, Modifier)
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_seasonal_decorations),
        hint = if (state.seasonalDecorationsEnabled) {
            state.seasonalTheme.enabledHint()
        } else {
            stringResource(Res.string.settings_disabled)
        },
        enabled = state.seasonalDecorationsEnabled,
        onClick = { onEvent(SettingsState.Event.SeasonalDecorationsToggled) },
        onLongClick = rememberSeasonalThemePicker(state.seasonalThemeOverride, onEvent),
        modifier = Modifier
            .testTag("settings_seasonal_decorations")
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_posters))
    SettingsTvIconChoiceRow(
        label = stringResource(Res.string.settings_poster_size_title),
        hint = "",
        choices = PosterCardSize.entries.map { SettingsTvIconChoice(it, it.icon(), it.label()) },
        selected = state.posterCardSize,
        onSelected = { onEvent(SettingsState.Event.PosterCardSizeSelected(it)) },
        firstChoiceModifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    SettingsTvIconChoiceRow(
        label = stringResource(Res.string.settings_title_card_layout_title),
        hint = state.titleCardLayout.hint(),
        choices = TitleCardLayout.entries.map { SettingsTvIconChoice(it, it.icon(), it.label()) },
        selected = state.titleCardLayout,
        onSelected = { onEvent(SettingsState.Event.TitleCardLayoutSelected(it)) },
        firstChoiceModifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_show_catalog_title_year),
        enabled = state.showCatalogTitleYear,
        onClick = { onEvent(SettingsState.Event.ShowCatalogTitleYearToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_show_episode_flags),
        enabled = state.showEpisodeFlags,
        onClick = { onEvent(SettingsState.Event.ShowEpisodeFlagsToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_show_library_title_year),
        enabled = state.showLibraryTitleYear,
        onClick = { onEvent(SettingsState.Event.ShowLibraryTitleYearToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    ToggleRow(
        label = stringResource(Res.string.settings_minimal_details),
        enabled = state.minimalDetails,
        onClick = { onEvent(SettingsState.Event.MinimalDetailsToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_mobile_section_library))
    SettingsTvIconChoiceRow(
        label = stringResource(Res.string.settings_library_continue_watching_card_size_title),
        hint = "",
        choices = LibraryContinueWatchingCardSize.entries.map {
            SettingsTvIconChoice(it, it.icon(), it.label())
        },
        selected = state.libraryContinueWatchingCardSize,
        onSelected = { onEvent(SettingsState.Event.LibraryContinueWatchingCardSizeSelected(it)) },
        firstChoiceModifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_sections_order))
    pickerRow(SettingsTvPicker.LIBRARY_TAB_ORDER, Modifier)
    SettingsDivider()
    pickerRow(SettingsTvPicker.HOME_BLOCKS, Modifier)
    SettingsDivider()
    pickerRow(SettingsTvPicker.DETAILS_SECTIONS, Modifier)
    SettingsBlockGap()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_new_episodes))
    ToggleRow(
        label = stringResource(Res.string.settings_new_episodes_section),
        hint = if (state.newEpisodesSectionEnabled) {
            stringResource(Res.string.settings_new_episodes_section_enabled)
        } else {
            stringResource(Res.string.settings_disabled)
        },
        enabled = state.newEpisodesSectionEnabled,
        onClick = { onEvent(SettingsState.Event.NewEpisodesSectionToggled) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    // Список источников без включённого блока ни на что не влияет.
    if (state.newEpisodesSectionEnabled) {
        SettingsDivider()
        pickerRow(SettingsTvPicker.NEW_EPISODES_SOURCES, Modifier)
    }
}
