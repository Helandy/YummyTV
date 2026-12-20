package su.afk.yummy.tv.core.navigation.host

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/** Создаёт стек Navigation 3 с сохранением состояния на Android и в памяти окна на Desktop/iOS. */
@Composable
internal expect fun rememberPlatformNavBackStack(vararg elements: NavKey): NavBackStack<NavKey>
