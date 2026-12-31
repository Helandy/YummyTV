package su.afk.yummy.tv.feature.player.ui.tv.view.player.exo

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSystemVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.tv.model.PanelReturnFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanel
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerVolumeKeysState
import kotlin.math.roundToInt

internal fun TvPlayerPanel?.toReturnFocusTarget(): PanelReturnFocusTarget? = when (this) {
    TvPlayerPanel.Quality -> PanelReturnFocusTarget.Quality
    TvPlayerPanel.Dubbing -> PanelReturnFocusTarget.Dubbing
    TvPlayerPanel.Balancer -> PanelReturnFocusTarget.Balancer
    TvPlayerPanel.Episodes -> PanelReturnFocusTarget.Episodes
    TvPlayerPanel.PlayerSettings -> PanelReturnFocusTarget.PlayerSettings
    TvPlayerPanel.Alloha -> PanelReturnFocusTarget.Alloha
    null -> null
}

internal fun handleTvPlayerVolumeKeyEvent(
    event: KeyEvent,
    advancedVolumeEnabled: Boolean,
    volumeKeysEnabled: Boolean,
    volumeController: PlayerVolumeController,
    systemVolume: PlayerSystemVolumeController,
    volumeKeys: TvPlayerVolumeKeysState,
): Boolean {
    // «Продвинутая» громкость меняет внутренний уровень плеера (±1%, 0–200%),
    // иначе — системную (если включён перехват). Без обеих настроек кнопки
    // уходят системе — поведение по умолчанию не меняем.
    if (!advancedVolumeEnabled && !volumeKeysEnabled) return false
    if (event.type != KeyEventType.KeyDown) {
        return event.key == Key.VolumeUp || event.key == Key.VolumeDown
    }
    val up = when (event.key) {
        Key.VolumeUp -> true
        Key.VolumeDown -> false
        else -> return false
    }
    if (advancedVolumeEnabled) {
        volumeKeys.show(volumeController.stepBy(if (up) 1 else -1))
    } else {
        val fraction = systemVolume.stepBy(if (up) 0.01f else -0.01f)
        volumeKeys.show((fraction * 100f).roundToInt())
    }
    return true
}
