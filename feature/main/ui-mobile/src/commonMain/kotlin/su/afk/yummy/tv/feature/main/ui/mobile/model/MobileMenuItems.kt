package su.afk.yummy.tv.feature.main.ui.mobile.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mobile_tab_profile
import su.afk.yummy.tv.feature.main.resources.main_tab_catalog
import su.afk.yummy.tv.feature.main.resources.main_tab_community
import su.afk.yummy.tv.feature.main.resources.main_tab_home
import su.afk.yummy.tv.feature.main.resources.main_tab_library
/** Вкладки мобильной навигации (бар или рейка) в порядке показа. */
@Composable
internal fun mobileMenuItems(
    unreadNotificationsCount: Int,
    avatarUrl: String,
): List<MobileMenuItem<RootTab>> = listOf(
    MobileMenuItem(
        stringResource(Res.string.main_tab_community),
        RootTab.COMMUNITY,
        Icons.Default.Groups,
    ),
    MobileMenuItem(
        stringResource(Res.string.main_tab_catalog),
        RootTab.CATALOG,
        Icons.Default.GridView,
    ),
    MobileMenuItem(
        stringResource(Res.string.main_tab_home),
        RootTab.HOME,
        Icons.Default.Home,
        hasSeasonalDecor = true,
    ),
    MobileMenuItem(
        stringResource(Res.string.main_tab_library),
        RootTab.LIBRARY,
        Icons.AutoMirrored.Filled.List,
    ),
    MobileMenuItem(
        stringResource(Res.string.main_mobile_tab_profile),
        RootTab.ACCOUNT,
        Icons.Default.AccountCircle,
        badgeCount = unreadNotificationsCount,
        avatarUrl = avatarUrl,
    ),
)
