package su.afk.yummy.tv.feature.player.ui.mobile.navigator

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.IMobilePlayerEntry
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

/**
 * Точка входа мобильного плеера в Navigation 3.
 * На Android открывает отдельную `PlayerActivity` (для PiP), на остальных платформах рисует
 * встроенный экран плеера.
 */
class PlayerNavRegistrar : IMobilePlayerEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerDestination>(clazzContentKey = { PLAYER_CONTENT_KEY }) { dest ->
                PlayerDestinationEntry(dest = dest, nav = nav)
            }
        }
}

@Composable
internal expect fun PlayerDestinationEntry(
    dest: PlayerDestination,
    nav: INavigationManager,
)
