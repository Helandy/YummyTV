package su.afk.yummy.tv.feature.main.ui.desktop.model

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_account
import su.afk.yummy.tv.core.designsystem.desktop.desktop_catalog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collections
import su.afk.yummy.tv.core.designsystem.desktop.desktop_community
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.desktop_history
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_schedule
import su.afk.yummy.tv.core.designsystem.desktop.desktop_settings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later
import su.afk.yummy.tv.core.navigation.root.RootTab

internal enum class Section(
    val rootTab: RootTab,
    val tag: String,
    val titleRes: StringResource,
    val icon: ImageVector,
    val footer: Boolean = false,
    val showInSidebar: Boolean = true,
) {
    Schedule(RootTab.SCHEDULE, "schedule", Res.string.desktop_schedule, DesktopIcons.Schedule),
    Catalog(RootTab.CATALOG, "catalog", Res.string.desktop_catalog, DesktopIcons.CatalogGrid),
    Home(RootTab.HOME, "home", Res.string.desktop_home, DesktopIcons.Home),
    Collections(RootTab.COLLECTIONS, "collections", Res.string.desktop_collections, DesktopIcons.Collections),
    Posts(RootTab.POSTS, "posts", Res.string.desktop_posts, DesktopIcons.Article),
    Community(RootTab.COMMUNITY, "community", Res.string.desktop_community, DesktopIcons.Users),
    Library(RootTab.LIBRARY, "library", Res.string.desktop_library, DesktopIcons.Library),
    History(RootTab.HISTORY, "history", Res.string.desktop_history, DesktopIcons.History),
    WatchLater(RootTab.WATCH_LATER, "watchLater", Res.string.desktop_watch_later, DesktopIcons.WatchLater),
    Downloads(RootTab.DOWNLOADS, "downloads", Res.string.desktop_downloads, DesktopIcons.Downloads),
    Player(RootTab.PLAYER, "playback", Res.string.desktop_playback, DesktopIcons.Player, showInSidebar = false),
    Account(RootTab.ACCOUNT, "account", Res.string.desktop_account, DesktopIcons.Account, showInSidebar = false),
    Settings(RootTab.SETTINGS, "settings", Res.string.desktop_settings, DesktopIcons.Settings, footer = true);

    companion object {
        fun fromRootTab(tab: RootTab): Section =
            entries.firstOrNull { it.rootTab == tab } ?: Home
    }
}
