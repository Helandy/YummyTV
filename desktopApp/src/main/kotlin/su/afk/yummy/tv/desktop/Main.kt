package su.afk.yummy.tv.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.map.Mapper
import coil3.request.crossfade
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.stringResource
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_brand
import su.afk.yummy.tv.core.designsystem.desktop.tray_exit
import su.afk.yummy.tv.core.designsystem.desktop.tray_mode
import su.afk.yummy.tv.core.designsystem.desktop.tray_show
import su.afk.yummy.tv.core.model.anime.utils.normalizeYaniStaticUrl
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailFetcher
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailKeyer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.feature.main.ui.desktop.DesktopScreen
import java.awt.CheckboxMenuItem
import java.awt.Color
import java.awt.Desktop
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Image
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.Rectangle
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.util.Locale
import java.util.prefs.Preferences
import javax.imageio.ImageIO

fun main(args: Array<String>) = application {
    var visible by remember { mutableStateOf(true) }
    val requests = remember { Channel<String>(16) }
    val links = remember { requests.receiveAsFlow() }
    DisposableEffect(Unit) {
        args.forEach { requests.trySend(it) }
        val desktop = if (Desktop.isDesktopSupported()) Desktop.getDesktop() else null
        if (desktop?.isSupported(Desktop.Action.APP_OPEN_URI) == true) {
            desktop.setOpenURIHandler {
                visible = true
                requests.trySend(it.uri.toString())
            }
        }
        onDispose { requests.close() }
    }
    val prefs = remember { Preferences.userRoot().node("su/afk/yummy/desktop") }
    val bounds = remember {
        Rectangle(prefs.getInt("x", 0), prefs.getInt("y", 0), prefs.getInt("w", 1160), prefs.getInt("h", 780))
    }
    val position = remember { resolveDesktopWindowPosition(prefs, bounds) }
    val state = rememberWindowState(position = position, width = bounds.width.dp, height = bounds.height.dp)
    val graph = remember { initDesktopKoinApplication() }
    DisposableEffect(Unit) { onDispose { graph.close() } }
    var tray by remember { mutableStateOf<TrayIcon?>(null) }
    val show = stringResource(Res.string.tray_show)
    val quit = stringResource(Res.string.tray_exit)
    val mode = stringResource(Res.string.tray_mode)
    DisposableEffect(Unit) {
        tray = installDesktopSystemTray(
            prefs = prefs,
            showLabel = show,
            modeLabel = mode,
            quitLabel = quit,
            onShow = { visible = true },
            onExit = ::exitApplication,
        )
        onDispose { tray?.let { SystemTray.getSystemTray().remove(it) } }
    }
    var previousPlacement by remember { mutableStateOf(WindowPlacement.Floating) }
    Window(
        visible = visible,
        onCloseRequest = {
            if (tray != null && prefs.getBoolean("stayInTray", false)) visible = false else exitApplication()
        },
        title = stringResource(Res.string.desktop_brand),
        state = state,
    ) {
        DisposableEffect(window) {
            window.minimumSize = Dimension(540, 460)
            val listener = createWindowBoundsListener(state, prefs)
            window.addWindowListener(listener)
            onDispose { window.removeWindowListener(listener) }
        }
        DesktopScreen(
            koin = graph.koin,
            links = links,
            notifyEpisode = { message ->
                tray?.displayMessage("YummyTV", message, TrayIcon.MessageType.INFO)
            },
            onFullscreenChanged = { fullscreen ->
                if (fullscreen) {
                    if (state.placement != WindowPlacement.Fullscreen) {
                        previousPlacement = state.placement
                        state.placement = WindowPlacement.Fullscreen
                    }
                } else if (state.placement == WindowPlacement.Fullscreen) {
                    state.placement = previousPlacement
                }
            },
        )
    }
}

private fun resolveDesktopWindowPosition(
    prefs: Preferences,
    bounds: Rectangle,
): WindowPosition {
    val screens = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
    return if (prefs.get("x", null) != null &&
        screens.any { it.defaultConfiguration.bounds.contains(bounds.x, bounds.y) }
    ) {
        WindowPosition(bounds.x.dp, bounds.y.dp)
    } else {
        WindowPosition.PlatformDefault
    }
}

private fun initDesktopKoinApplication(): KoinApplication = koinApplication {
    allowOverride(false)
    modules(desktopMainArchitectureModules())
}.also { app ->
    val language = app.koin.get<ClientSettingsRepository>().state.value.interfaceLanguage
    if (language != "system") Locale.setDefault(Locale.forLanguageTag(language))
    val resolver = app.koin.get<EpisodeThumbnailResolver>()
    val cacheIO = app.koin.get<KodikThumbnailCacheIO>()
    val cacheDir = app.koin.get<AppDirectories>().cacheDir
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .crossfade(true)
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .components {
                add(
                    Mapper<String, String> { data, _ ->
                        normalizeYaniStaticUrl(data).takeIf { it != data }
                    },
                )
                add(EpisodeThumbnailKeyer())
                add(EpisodeThumbnailFetcher.Factory(resolver, cacheIO))
            }
            .build()
    }
}

private fun loadDesktopTrayIconImage(): Image = runCatching {
    TrayIcon::class.java.getResourceAsStream("/icon.png")?.use(ImageIO::read)
}.getOrNull() ?: BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB).also { fallback ->
    fallback.createGraphics().apply {
        color = Color(114, 71, 218)
        fillRoundRect(0, 0, 32, 32, 10, 10)
        color = Color.WHITE
        fillPolygon(intArrayOf(10, 10, 25), intArrayOf(6, 26, 16), 3)
        dispose()
    }
}

private fun installDesktopSystemTray(
    prefs: Preferences,
    showLabel: String,
    modeLabel: String,
    quitLabel: String,
    onShow: () -> Unit,
    onExit: () -> Unit,
): TrayIcon? {
    if (!SystemTray.isSupported()) return null
    return runCatching {
        val icon = loadDesktopTrayIconImage()
        val popup = PopupMenu().apply {
            add(MenuItem(showLabel).apply { addActionListener { onShow() } })
            add(
                CheckboxMenuItem(modeLabel, prefs.getBoolean("stayInTray", false)).apply {
                    addItemListener { prefs.putBoolean("stayInTray", this.state) }
                },
            )
            add(MenuItem(quitLabel).apply { addActionListener { onExit() } })
        }
        TrayIcon(icon, "YummyTV", popup).apply {
            isImageAutoSize = true
            addActionListener { onShow() }
            SystemTray.getSystemTray().add(this)
        }
    }.getOrNull()
}

private fun createWindowBoundsListener(
    state: WindowState,
    prefs: Preferences,
): WindowAdapter = object : WindowAdapter() {
    override fun windowClosing(event: WindowEvent) {
        if (state.placement != WindowPlacement.Floating) return
        val rect = event.window.bounds
        prefs.putInt("x", rect.x)
        prefs.putInt("y", rect.y)
        prefs.putInt("w", rect.width)
        prefs.putInt("h", rect.height)
    }
}
