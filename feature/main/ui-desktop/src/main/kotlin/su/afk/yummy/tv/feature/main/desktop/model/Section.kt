package su.afk.yummy.tv.feature.main.desktop.model

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_account
import su.afk.yummy.tv.core.designsystem.desktop.desktop_catalog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_community
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collections
import su.afk.yummy.tv.core.designsystem.desktop.desktop_history
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_schedule
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later
import su.afk.yummy.tv.core.designsystem.desktop.desktop_settings

internal enum class Section(
    val tag: String,
    val titleRes: StringResource,
    val icon: ImageVector,
    val footer: Boolean = false,
) {
    Home("home", Res.string.desktop_home, DesktopIcons.Home),
    Catalog("catalog", Res.string.desktop_catalog, DesktopIcons.Search),
    Community("community", Res.string.desktop_community, DesktopIcons.Search),
    Posts("posts", Res.string.desktop_posts, DesktopIcons.Library),
    Collections("collections", Res.string.desktop_collections, DesktopIcons.Library),
    Schedule("schedule", Res.string.desktop_schedule, DesktopIcons.Schedule),
    Library("library", Res.string.desktop_library, DesktopIcons.Library),
    History("history", Res.string.desktop_history, DesktopIcons.History),
    WatchLater("watchLater", Res.string.desktop_watch_later, DesktopIcons.Library),
    Downloads("downloads", Res.string.desktop_downloads, DesktopIcons.Downloads),
    Player("playback", Res.string.desktop_playback, DesktopIcons.Player),
    Account("account", Res.string.desktop_account, DesktopIcons.Account, footer = true),
    Settings("settings", Res.string.desktop_settings, DesktopIcons.Settings, footer = true),
}
