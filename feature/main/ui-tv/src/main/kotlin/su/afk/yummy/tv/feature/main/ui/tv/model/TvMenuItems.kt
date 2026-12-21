package su.afk.yummy.tv.feature.main.ui.tv.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_tab_catalog
import su.afk.yummy.tv.feature.main.resources.main_tab_collections
import su.afk.yummy.tv.feature.main.resources.main_tab_history
import su.afk.yummy.tv.feature.main.resources.main_tab_home
import su.afk.yummy.tv.feature.main.resources.main_tab_library
import su.afk.yummy.tv.feature.main.resources.main_tab_news
import su.afk.yummy.tv.feature.main.resources.main_tab_schedule
/** Вкладки бокового меню TV в порядке показа (аккаунт рисуется отдельно, внизу меню). */
internal val tvMenuItems: List<TvMenuItem> = listOf(
    TvMenuItem(Res.string.main_tab_schedule, RootTab.SCHEDULE, Icons.Default.CalendarMonth),
    TvMenuItem(Res.string.main_tab_catalog, RootTab.CATALOG, Icons.Default.GridView),
    TvMenuItem(Res.string.main_tab_home, RootTab.HOME, Icons.Default.Home),
    TvMenuItem(Res.string.main_tab_collections, RootTab.COLLECTIONS, Icons.Filled.CollectionsBookmark),
    TvMenuItem(Res.string.main_tab_news, RootTab.POSTS, Icons.Default.Newspaper),
    TvMenuItem(Res.string.main_tab_library, RootTab.LIBRARY, Icons.AutoMirrored.Filled.List),
    TvMenuItem(Res.string.main_tab_history, RootTab.HISTORY, Icons.Default.History),
)
