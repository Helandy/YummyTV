package su.afk.yummy.tv.core.navigation.host

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

@Composable
internal actual fun rememberPlatformNavBackStack(vararg elements: NavKey): NavBackStack<NavKey> =
    remember { NavBackStack(*elements) }
