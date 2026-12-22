package su.afk.yummy.tv.core.navigation.host

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

@Composable
internal actual fun rememberPlatformNavBackStack(vararg elements: NavKey): NavBackStack<NavKey> =
    rememberNavBackStack(*elements)
