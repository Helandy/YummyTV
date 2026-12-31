package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.ui.input.key.KeyEvent
import androidx.media3.common.Player
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSystemVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerKeyAction
import su.afk.yummy.tv.feature.player.ui.mobile.utils.toMobilePlayerKeyAction
import kotlin.math.roundToInt

internal fun handleMobilePlayerKeyEvent(
    event: KeyEvent,
    blocked: Boolean,
    wantsPlay: Boolean,
    player: Player,
    seekController: PlayerSeekController,
    onShowOverlay: () -> Unit,
): Boolean {
    if (blocked) return false
    when (event.toMobilePlayerKeyAction()) {
        MobilePlayerKeyAction.PlayPause -> if (wantsPlay) player.pause() else player.play()
        MobilePlayerKeyAction.SeekBackward -> seekController.stepSeek(StepSeekDirection.Backward)
        MobilePlayerKeyAction.SeekForward -> seekController.stepSeek(StepSeekDirection.Forward)
        null -> return false
    }
    onShowOverlay()
    return true
}

internal fun canHideMobilePlayerOverlay(
    wantsPlay: Boolean,
    trackSheetOpen: Boolean,
    settingsMenuOpen: Boolean,
    orientationSheetOpen: Boolean,
    episodesExpanded: Boolean,
    isSeeking: Boolean,
    recoveryHintVisible: Boolean,
    tutorialBlocksPlayback: Boolean,
    isCasting: Boolean,
): Boolean = wantsPlay &&
    !trackSheetOpen &&
    !settingsMenuOpen &&
    !orientationSheetOpen &&
    !episodesExpanded &&
    !isSeeking &&
    !recoveryHintVisible &&
    !tutorialBlocksPlayback &&
    !isCasting

internal fun readMobilePlayerVolume(
    advancedVolumeEnabled: Boolean,
    volumeController: PlayerVolumeController,
    systemVolume: PlayerSystemVolumeController,
): Float = if (advancedVolumeEnabled) {
    volumeController.volume.value
} else {
    systemVolume.currentFraction()
}

internal fun applyMobilePlayerVolume(
    level: Float,
    advancedVolumeEnabled: Boolean,
    volumeController: PlayerVolumeController,
    systemVolume: PlayerSystemVolumeController,
) {
    if (advancedVolumeEnabled) {
        volumeController.setPercent((level * 100f).roundToInt())
    } else {
        systemVolume.setFraction(level)
    }
}
