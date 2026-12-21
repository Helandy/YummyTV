package su.afk.yummy.tv.feature.settings.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_collections
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_comments
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_description
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_info
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_rating
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_reviews
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_screenshots
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_similar
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_universe
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_video
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_announcements
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_collections
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_hero
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_my_new_episodes
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_releases
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_titles
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_quick_actions
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_recommendations
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_completed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_dropped
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_favorites
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_history
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_planned
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_postponed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_watching

internal fun homeBlockLabel(kind: HomeBlockKind): StringResource = when (kind) {
    HomeBlockKind.HERO -> Res.string.settings_home_block_hero
    HomeBlockKind.CONTINUE_WATCHING -> Res.string.settings_home_block_continue_watching
    HomeBlockKind.MY_NEW_EPISODES -> Res.string.settings_home_block_my_new_episodes
    HomeBlockKind.NEW_RELEASES -> Res.string.settings_home_block_new_releases
    HomeBlockKind.NEW_TITLES -> Res.string.settings_home_block_new_titles
    HomeBlockKind.RECOMMENDATIONS -> Res.string.settings_home_block_recommendations
    HomeBlockKind.ANNOUNCEMENTS -> Res.string.settings_home_block_announcements
    HomeBlockKind.COLLECTIONS -> Res.string.settings_home_block_collections
    HomeBlockKind.QUICK_ACTIONS -> Res.string.settings_home_block_quick_actions
}

internal fun detailsLabel(kind: DetailsSectionKind): StringResource = when (kind) {
    DetailsSectionKind.INFO -> Res.string.settings_details_section_info
    DetailsSectionKind.DESCRIPTION -> Res.string.settings_details_section_description
    DetailsSectionKind.SCREENSHOTS -> Res.string.settings_details_section_screenshots
    DetailsSectionKind.VIDEO -> Res.string.settings_details_section_video
    DetailsSectionKind.RATING -> Res.string.settings_details_section_rating
    DetailsSectionKind.UNIVERSE -> Res.string.settings_details_section_universe
    DetailsSectionKind.SIMILAR -> Res.string.settings_details_section_similar
    DetailsSectionKind.COLLECTIONS -> Res.string.settings_details_section_collections
    DetailsSectionKind.REVIEWS -> Res.string.settings_details_section_reviews
    DetailsSectionKind.COMMENTS -> Res.string.settings_details_section_comments
}

internal fun libraryTabLabel(tab: LibraryTabKind): StringResource = when (tab) {
    LibraryTabKind.HISTORY -> Res.string.settings_library_tab_history
    LibraryTabKind.CONTINUE_WATCHING -> Res.string.settings_library_tab_continue_watching
    LibraryTabKind.WATCHING -> Res.string.settings_library_tab_watching
    LibraryTabKind.PLANNED -> Res.string.settings_library_tab_planned
    LibraryTabKind.COMPLETED -> Res.string.settings_library_tab_completed
    LibraryTabKind.POSTPONED -> Res.string.settings_library_tab_postponed
    LibraryTabKind.DROPPED -> Res.string.settings_library_tab_dropped
    LibraryTabKind.FAVORITES -> Res.string.settings_library_tab_favorites
}
