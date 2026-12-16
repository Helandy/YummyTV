package su.afk.yummy.tv.core.preferences.settings

import kotlinx.coroutines.flow.Flow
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

/** Оформление интерфейса: тема, постеры, порядок и размеры карточек. */
interface AppearanceSettingsStore {

    val posterCardSize: Flow<PosterCardSize>
    val titleCardLayout: Flow<TitleCardLayout>
    val showCatalogTitleYear: Flow<Boolean>

    /** Показывать у серий пометки «филлер» и «рекап». */
    val showEpisodeFlags: Flow<Boolean>

    /** Минималистичный вид деталки на ТВ: hero и одна строка вкладок вместо ленты секций. */
    val minimalDetails: Flow<Boolean>
    val showLibraryTitleYear: Flow<Boolean>
    val libraryContinueWatchingCardSize: Flow<LibraryContinueWatchingCardSize>
    val librarySort: Flow<LibrarySort>
    val librarySortDirection: Flow<LibrarySortDirection>
    val appTheme: Flow<AppTheme>
    val backgroundStyle: Flow<BackgroundStyle>
    val navTransitionStyle: Flow<NavTransitionStyle>
    val mobileNavigationBarStyle: Flow<MobileNavigationBarStyle>

    /** Порядок вкладок на экране библиотеки. */
    val libraryTabOrder: Flow<List<LibraryTabKind>>

    /** Блоки главной: порядок списка — порядок на экране, [HomeBlockConfig.enabled] — видимость. */
    val homeBlocks: Flow<List<HomeBlockConfig>>

    /** Блоки ленты деталей: порядок списка — порядок на экране, [DetailsSectionConfig.enabled] — видимость. */
    val detailsSections: Flow<List<DetailsSectionConfig>>

    /** Показывать ли праздничное оформление (гирлянда, тыквы) в сезон. */
    val seasonalDecorationsEnabled: Flow<Boolean>

    /** Показывать ли на главной блок новых серий из списков пользователя. */
    val newEpisodesSectionEnabled: Flow<Boolean>

    /** Списки, по которым блок новых серий отбирает тайтлы. */
    val newEpisodesSources: Flow<Set<NewEpisodesSource>>

    suspend fun setPosterCardSize(size: PosterCardSize)
    suspend fun setTitleCardLayout(layout: TitleCardLayout)
    suspend fun setShowCatalogTitleYear(enabled: Boolean)
    suspend fun setShowEpisodeFlags(enabled: Boolean)
    suspend fun setMinimalDetails(enabled: Boolean)
    suspend fun setShowLibraryTitleYear(enabled: Boolean)
    suspend fun setLibraryContinueWatchingCardSize(size: LibraryContinueWatchingCardSize)
    suspend fun setLibrarySort(sort: LibrarySort)
    suspend fun setLibrarySortDirection(direction: LibrarySortDirection)
    suspend fun setAppTheme(theme: AppTheme)
    suspend fun setBackgroundStyle(style: BackgroundStyle)
    suspend fun setNavTransitionStyle(style: NavTransitionStyle)
    suspend fun setMobileNavigationBarStyle(style: MobileNavigationBarStyle)
    suspend fun setLibraryTabOrder(order: List<LibraryTabKind>)
    suspend fun setHomeBlocks(blocks: List<HomeBlockConfig>)
    suspend fun setDetailsSections(sections: List<DetailsSectionConfig>)
    suspend fun setNewEpisodesSectionEnabled(enabled: Boolean)
    suspend fun selectSeasonalTheme(theme: SeasonalTheme?)

    suspend fun setSeasonalDecorationsEnabled(enabled: Boolean)

    /** Запоминает праздничный период, о котором пользователю уже показали диалог. */
    suspend fun setSeasonalAnnouncedKey(key: String)
    suspend fun setNewEpisodesSources(sources: Set<NewEpisodesSource>)

    companion object {
        val defaultLibraryTabOrder: List<LibraryTabKind> = LibraryTabKind.entries
    }
}
