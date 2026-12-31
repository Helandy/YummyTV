package su.afk.yummy.tv.feature.player.ui.mobile.utils

import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import kotlin.concurrent.Volatile

/**
 * Мост между Compose-экраном плеера и корневым `UIViewController` в `iosApp`
 * для управления ориентацией экрана, скрытием status bar и home indicator.
 */
object IosPlayerWindowBridge {
    @Volatile
    var isPlayerActive: Boolean = false
        private set

    @Volatile
    var orientationMode: PlayerOrientationMode = PlayerOrientationMode.SYSTEM
        private set

    @Volatile
    var hideSystemBars: Boolean = false
        private set

    /** Колбэк из Swift (`PlayerContainerViewController`) для немедленного обновления геометрии и баров. */
    var onWindowPolicyChanged: (() -> Unit)? = null

    fun enterPlayer(
        mode: PlayerOrientationMode,
        hideBars: Boolean,
    ) {
        isPlayerActive = true
        orientationMode = mode
        hideSystemBars = hideBars
        onWindowPolicyChanged?.invoke()
    }

    fun updateOrientation(mode: PlayerOrientationMode) {
        if (orientationMode != mode) {
            orientationMode = mode
            onWindowPolicyChanged?.invoke()
        }
    }

    fun exitPlayer() {
        isPlayerActive = false
        orientationMode = PlayerOrientationMode.SYSTEM
        hideSystemBars = false
        onWindowPolicyChanged?.invoke()
    }
}
