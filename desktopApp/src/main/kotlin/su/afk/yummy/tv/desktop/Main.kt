package su.afk.yummy.tv.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.compose.resources.stringResource
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_brand
import su.afk.yummy.tv.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.tv.feature.main.desktop.DesktopScreen
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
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
            modules(desktopMainArchitectureModules())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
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
        DesktopScreen(koin = graph.koin)
    }
}
