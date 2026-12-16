package su.afk.yummy.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.ktor.client.HttpClient
import org.jetbrains.compose.resources.stringResource
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import su.afk.yummy.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.desktop.downloads.DownloadManager
import su.afk.yummy.desktop.resources.Res
import su.afk.yummy.desktop.resources.desktop_brand
import su.afk.yummy.desktop.view.DesktopScreen
import su.afk.yummy.dreamerscast.DreamerscastResolver
import su.afk.yummy.playback.DesktopPlaybackEngine
import su.afk.yummy.settings.domain.repository.ClientSettingsRepository
import su.afk.yummy.tv.core.network.platformClient
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.io.File
import java.util.prefs.Preferences

fun main() = application {
    val prefs = remember { Preferences.userRoot().node("su/afk/yummy/desktop") }
    val bounds = remember {
        Rectangle(prefs.getInt("x", 0), prefs.getInt("y", 0), prefs.getInt("w", 1160), prefs.getInt("h", 780))
    }
    val position = remember {
        val screens = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
        if (prefs.get("x", null) != null && screens.any { it.defaultConfiguration.bounds.contains(bounds.x, bounds.y) })
            WindowPosition(bounds.x.dp, bounds.y.dp) else WindowPosition.PlatformDefault
    }
    val state = rememberWindowState(position = position, width = bounds.width.dp, height = bounds.height.dp)
    val graph = remember {
        koinApplication {
            modules(
                desktopMainArchitectureModules() + module {
                    single { platformClient() }
                    single { DownloadManager(File(get<ClientSettingsRepository>().state.value.downloadFolder)) }
                    factory {
                        val options = get<ClientSettingsRepository>().state.value
                        DreamerscastResolver(get(), options.mirrorBaseUrl, options.mirrorHeaderName, options.mirrorToken)
                    }
                    single { DesktopPlaybackEngine() }
                },
            )
        }
    }
    val settings = graph.koin.get<ClientSettingsRepository>()
    val options by settings.state.collectAsState()
    val downloads = graph.koin.get<DownloadManager>()
    val services = remember {
        DesktopServices(
            settings = settings,
            downloads = downloads,
        )
    }
    val resolver = remember(options.mirrorBaseUrl, options.mirrorHeaderName, options.mirrorToken) {
        graph.koin.get<DreamerscastResolver>()
    }
    val engine = graph.koin.get<DesktopPlaybackEngine>()
    DisposableEffect(Unit) {
        onDispose {
            downloads.close()
            engine.close()
            graph.koin.get<HttpClient>().close()
            graph.koin.get<HttpClient>(named("YaniDesktopHttpClient")).close()
            graph.close()
        }
    }
    Window(onCloseRequest = ::exitApplication, title = stringResource(Res.string.desktop_brand), state = state) {
        DisposableEffect(window) {
            window.minimumSize = Dimension(540, 460)
            val listener = object : java.awt.event.WindowAdapter() {
                override fun windowClosing(event: java.awt.event.WindowEvent) {
                    if (state.placement != WindowPlacement.Floating) return
                    val rect = event.window.bounds
                    prefs.putInt("x", rect.x)
                    prefs.putInt("y", rect.y)
                    prefs.putInt("w", rect.width)
                    prefs.putInt("h", rect.height)
                }
            }
            window.addWindowListener(listener)
            onDispose { window.removeWindowListener(listener) }
        }
        DesktopScreen(
            koin = graph.koin,
            resolver = resolver,
            engine = engine,
            services = services,
        )
    }
}
