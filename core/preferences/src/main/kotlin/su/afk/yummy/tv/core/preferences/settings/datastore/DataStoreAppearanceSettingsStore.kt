package su.afk.yummy.tv.core.preferences.settings.datastore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.DetailsSectionConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockConfig
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.appThemeKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.backgroundStyleKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.detailsSectionsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.homeBlocksKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.libraryContinueWatchingCardSizeKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.librarySortDirectionKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.librarySortKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.libraryTabOrderKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.minimalDetailsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.mobileNavigationBarStyleKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.navTransitionStyleKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.newEpisodesSectionEnabledKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.newEpisodesSourcesKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.posterCardSizeKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.seasonalAnnouncedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.seasonalDecorationsEnabledKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.seasonalThemeOverrideKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.showCatalogTitleYearKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.showEpisodeFlagsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.showLibraryTitleYearKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.titleCardLayoutKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DataStoreAppearanceSettingsStore @Inject constructor(
    private val store: SettingsDataStore,
) : AppearanceSettingsStore {

    override val posterCardSize: Flow<PosterCardSize> =
        store.enumFlow(posterCardSizeKey, PosterCardSize.STANDARD)
    override val titleCardLayout: Flow<TitleCardLayout> =
        store.enumFlow(titleCardLayoutKey, TitleCardLayout.TILE)

    override val showCatalogTitleYear: Flow<Boolean> = store.boolean(showCatalogTitleYearKey, false)
    override val showEpisodeFlags: Flow<Boolean> = store.boolean(showEpisodeFlagsKey, true)
    override val minimalDetails: Flow<Boolean> = store.boolean(minimalDetailsKey, false)

    override val seasonalDecorationsEnabled: Flow<Boolean> =
        store.boolean(seasonalDecorationsEnabledKey, true)

    override val newEpisodesSectionEnabled: Flow<Boolean> =
        store.boolean(newEpisodesSectionEnabledKey, true)

    override val newEpisodesSources: Flow<Set<NewEpisodesSource>> =
        store.stringSet(newEpisodesSourcesKey).map { it.toNewEpisodesSources() }

    override val showLibraryTitleYear: Flow<Boolean> =
        store.boolean(showLibraryTitleYearKey, false)

    override val libraryContinueWatchingCardSize: Flow<LibraryContinueWatchingCardSize> =
        store.enumFlow(libraryContinueWatchingCardSizeKey, LibraryContinueWatchingCardSize.LARGE)

    override val librarySort: Flow<LibrarySort> =
        store.enumFlow(librarySortKey, LibrarySort.ADDED_DATE)

    override val librarySortDirection: Flow<LibrarySortDirection> =
        store.enumFlow(librarySortDirectionKey, LibrarySortDirection.DESC)

    override val appTheme: Flow<AppTheme> = store.enumFlow(appThemeKey, AppTheme.WARM_AMBER)

    override val backgroundStyle: Flow<BackgroundStyle> =
        store.enumFlow(backgroundStyleKey, BackgroundStyle.DARK)

    override val mobileNavigationBarStyle: Flow<MobileNavigationBarStyle> =
        store.enumFlow(mobileNavigationBarStyleKey, MobileNavigationBarStyle.STANDARD)

    override val navTransitionStyle: Flow<NavTransitionStyle> =
        store.enumFlow(navTransitionStyleKey, NavTransitionStyle.FADE_SCALE)

    override val libraryTabOrder: Flow<List<LibraryTabKind>> =
        store.data.map { prefs -> prefs[libraryTabOrderKey].toLibraryTabOrder() }

    override suspend fun setPosterCardSize(size: PosterCardSize) =
        store.setEnum(posterCardSizeKey, size)

    override suspend fun setTitleCardLayout(layout: TitleCardLayout) =
        store.setEnum(titleCardLayoutKey, layout)

    override suspend fun selectSeasonalTheme(theme: SeasonalTheme?) {
        store.edit { prefs ->
            if (theme == null) prefs.remove(seasonalThemeOverrideKey) else prefs[seasonalThemeOverrideKey] = theme.name
            prefs[seasonalDecorationsEnabledKey] = true
        }
    }

    override suspend fun setSeasonalDecorationsEnabled(enabled: Boolean) =
        store.setBoolean(seasonalDecorationsEnabledKey, enabled)

    override suspend fun setSeasonalAnnouncedKey(key: String) {
        store.edit { prefs -> prefs[seasonalAnnouncedKey] = key }
    }

    override suspend fun setNewEpisodesSectionEnabled(enabled: Boolean) =
        store.setBoolean(newEpisodesSectionEnabledKey, enabled)

    override suspend fun setNewEpisodesSources(sources: Set<NewEpisodesSource>) {
        store.edit { prefs -> prefs[newEpisodesSourcesKey] = sources.toStoredNames() }
    }

    override suspend fun setShowCatalogTitleYear(enabled: Boolean) =
        store.setBoolean(showCatalogTitleYearKey, enabled)

    override suspend fun setShowEpisodeFlags(enabled: Boolean) =
        store.setBoolean(showEpisodeFlagsKey, enabled)

    override suspend fun setMinimalDetails(enabled: Boolean) =
        store.setBoolean(minimalDetailsKey, enabled)

    override suspend fun setShowLibraryTitleYear(enabled: Boolean) =
        store.setBoolean(showLibraryTitleYearKey, enabled)

    override suspend fun setLibraryContinueWatchingCardSize(size: LibraryContinueWatchingCardSize) =
        store.setEnum(libraryContinueWatchingCardSizeKey, size)

    override suspend fun setLibrarySort(sort: LibrarySort) =
        store.setEnum(librarySortKey, sort)

    override suspend fun setLibrarySortDirection(direction: LibrarySortDirection) =
        store.setEnum(librarySortDirectionKey, direction)

    override suspend fun setMobileNavigationBarStyle(style: MobileNavigationBarStyle) =
        store.setEnum(mobileNavigationBarStyleKey, style)

    override suspend fun setAppTheme(theme: AppTheme) = store.setEnum(appThemeKey, theme)

    override suspend fun setBackgroundStyle(style: BackgroundStyle) =
        store.setEnum(backgroundStyleKey, style)

    override suspend fun setNavTransitionStyle(style: NavTransitionStyle) =
        store.setEnum(navTransitionStyleKey, style)

    override val homeBlocks: Flow<List<HomeBlockConfig>> = store.data.map { prefs ->
        prefs[homeBlocksKey].toHomeBlocks(prefs[newEpisodesSectionEnabledKey] ?: true)
    }

    override suspend fun setHomeBlocks(blocks: List<HomeBlockConfig>) {
        store.edit { prefs -> prefs[homeBlocksKey] = blocks.toHomeBlocksPreference() }
    }

    override val detailsSections: Flow<List<DetailsSectionConfig>> = store.data.map { prefs ->
        prefs[detailsSectionsKey].toDetailsSections()
    }

    override suspend fun setDetailsSections(sections: List<DetailsSectionConfig>) {
        store.edit { prefs -> prefs[detailsSectionsKey] = sections.toDetailsSectionsPreference() }
    }

    override suspend fun setLibraryTabOrder(order: List<LibraryTabKind>) {
        store.edit { prefs ->
            prefs[libraryTabOrderKey] = order.normalizedLibraryTabOrder()
                .joinToString(LIBRARY_TAB_ORDER_SEPARATOR) { it.name }
        }
    }
}
