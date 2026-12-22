package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.navigator.AccountDestination
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.collection.navigator.CollectionsCatalogDestination
import su.afk.yummy.tv.feature.community.navigator.CommunityDestination
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryHistoryDestination
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDestination
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterDestination

/** Корневые маршруты всех разделов бокового меню Desktop для общего `NavigationManager`. */
object DesktopRootTabs {
    fun provideRootTabs(): Map<RootTab, NavKey> = mapOf(
        RootTab.HOME to HomeDestination,
        RootTab.CATALOG to CatalogDestination(),
        RootTab.COMMUNITY to CommunityDestination,
        RootTab.POSTS to PostsDestination,
        RootTab.COLLECTIONS to CollectionsCatalogDestination,
        RootTab.SCHEDULE to ScheduleDestination,
        RootTab.LIBRARY to LibraryDestination,
        RootTab.HISTORY to LibraryHistoryDestination,
        RootTab.WATCH_LATER to WatchLaterDestination,
        RootTab.DOWNLOADS to VideoDownloadDestination,
        RootTab.PLAYER to PlayerDestination(
            iframeUrl = "",
            animeTitle = "",
            episode = "",
            playerName = "",
        ),
        RootTab.ACCOUNT to AccountDestination,
        RootTab.SETTINGS to SettingsDestination,
    )
}
