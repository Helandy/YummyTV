package su.afk.yummy.tv.feature.player.desktop.navigator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.feature.player.IDesktopPlayerEntry
import su.afk.yummy.tv.feature.player.desktop.PlayerDesktopScreen
import su.afk.yummy.tv.feature.player.desktop.engine.DesktopPlaybackBridge
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackViewModel
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

class PlayerDesktopNavRegistrar : IDesktopPlayerEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerDestination>(clazzContentKey = { PLAYER_CONTENT_KEY }) { dest ->
                val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
                val engine = remember(koin) { koin.get<PlaybackEngine>() }
                val bridge = remember(koin) { koin.get<DesktopPlaybackBridge>() }
                val settings = remember(koin) { koin.get<ClientSettingsRepository>() }
                val options by settings.state.collectAsState()
                val currentLink by bridge.currentLink.collectAsState()

                key(engine, options.mirrorBaseUrl, options.mirrorHeaderName, options.mirrorToken) {
                    val playerScope = rememberCoroutineScope()
                    val presenter = remember(playerScope) {
                        koin.get<PlaybackViewModel> {
                            parametersOf(
                                playerScope,
                                currentLink,
                                bridge::updateLink,
                                bridge::openRawUrl,
                            )
                        }
                    }
                    LaunchedEffect(presenter, dest) { presenter.open(dest) }
                    LaunchedEffect(currentLink) {
                        presenter.syncExternalUrl(currentLink)
                    }
                    val state by presenter.state.collectAsState()
                    PlayerDesktopScreen(
                        state = state,
                        effect = presenter.effect,
                        onEvent = presenter::onEvent,
                    )
                }
            }
        }
}
