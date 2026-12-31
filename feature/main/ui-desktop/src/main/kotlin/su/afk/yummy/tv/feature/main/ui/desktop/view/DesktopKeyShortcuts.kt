package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.ui.desktop.model.Section
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

internal fun Modifier.desktopWindowKeyShortcuts(
    activeSection: Section,
    isPlayerFullscreen: Boolean,
    engine: PlaybackEngine,
    navManager: INavigationManager,
): Modifier = onPreviewKeyEvent { event ->
    handleDesktopPreviewKey(event, activeSection, isPlayerFullscreen, engine, navManager)
}.onKeyEvent { event ->
    handleDesktopEscapeBack(event, navManager)
}

private fun handleDesktopPreviewKey(
    event: KeyEvent,
    activeSection: Section,
    isPlayerFullscreen: Boolean,
    engine: PlaybackEngine,
    navManager: INavigationManager,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (isPlayerFullscreen && event.key == Key.Escape) {
        engine.toggleFullscreen()
        return true
    }
    val primaryModifier = event.isCtrlPressed || event.isMetaPressed
    if (!isPlayerFullscreen && primaryModifier && event.key == Key.F) {
        navManager.switchRoot(RootTab.CATALOG)
        return true
    }
    return handleDesktopPlayerShortcut(event, activeSection, isPlayerFullscreen, primaryModifier, engine)
}

private fun handleDesktopPlayerShortcut(
    event: KeyEvent,
    activeSection: Section,
    isPlayerFullscreen: Boolean,
    primaryModifier: Boolean,
    engine: PlaybackEngine,
): Boolean {
    val playback = engine.state.value
    if (activeSection != Section.Player || !playback.ready) return false
    val allowShortcut = isPlayerFullscreen || primaryModifier
    when {
        event.key == Key.F11 -> engine.toggleFullscreen()
        allowShortcut && event.key == Key.F -> engine.toggleFullscreen()
        allowShortcut && event.key == Key.Spacebar -> engine.togglePause()
        allowShortcut && event.key == Key.DirectionLeft -> engine.seek(playback.positionSeconds - 10)
        allowShortcut && event.key == Key.DirectionRight -> engine.seek(playback.positionSeconds + 10)
        else -> return false
    }
    return true
}

private fun handleDesktopEscapeBack(
    event: KeyEvent,
    navManager: INavigationManager,
): Boolean {
    val topDestination = navManager.appBackStack.lastOrNull() ?: navManager.backStack.lastOrNull()
    val isRequiredUpdate = topDestination is UpdateDestination && topDestination.required
    val isEscapeKeyDown = event.type == KeyEventType.KeyDown && event.key == Key.Escape
    val hasBackEntry = navManager.appBackStack.isNotEmpty() || navManager.backStack.size > 1
    if (isEscapeKeyDown && !isRequiredUpdate && hasBackEntry) {
        navManager.back()
        return true
    }
    return false
}
