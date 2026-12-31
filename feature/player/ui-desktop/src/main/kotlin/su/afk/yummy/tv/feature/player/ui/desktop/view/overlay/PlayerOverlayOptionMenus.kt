package su.afk.yummy.tv.feature.player.ui.desktop.view.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_dubbing
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_quality
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import kotlin.math.abs

@Composable
internal fun PlayerOverlayOptionMenus(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    posMs: Long,
    openMenu: OverlayMenu,
    onOpenMenuChange: (OverlayMenu) -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    if (ui.dubbingNames.size > 1) {
        Box {
            PlayerControlPill(
                text = ui.activeDubbingLabel.ifBlank { stringResource(Res.string.desktop_dubbing) },
                onClick = { onOpenMenuChange(OverlayMenu.DUBBING) },
            )
            DropdownMenu(
                expanded = openMenu == OverlayMenu.DUBBING,
                onDismissRequest = { onOpenMenuChange(OverlayMenu.NONE) },
            ) {
                ui.dubbingNames.forEachIndexed { idx, dub ->
                    val prefix = if (idx == ui.currentDubbingIndex) "✓ " else ""
                    DropdownMenuItem(
                        text = { Text("$prefix$dub") },
                        onClick = {
                            onOpenMenuChange(OverlayMenu.NONE)
                            onEvent(PlayerState.Event.DubbingSelected(idx, posMs))
                        },
                    )
                }
            }
        }
    }

    if (ui.balancerNames.size > 1) {
        Box {
            PlayerControlPill(
                text = ui.activeBalancerLabel.ifBlank { stringResource(Res.string.desktop_playback) },
                onClick = { onOpenMenuChange(OverlayMenu.BALANCER) },
            )
            DropdownMenu(
                expanded = openMenu == OverlayMenu.BALANCER,
                onDismissRequest = { onOpenMenuChange(OverlayMenu.NONE) },
            ) {
                ui.balancerNames.forEachIndexed { idx, name ->
                    val prefix = if (idx == ui.currentBalancerIndex) "✓ " else ""
                    DropdownMenuItem(
                        text = { Text("$prefix$name") },
                        onClick = {
                            onOpenMenuChange(OverlayMenu.NONE)
                            onEvent(PlayerState.Event.BalancerSelected(idx, posMs))
                        },
                    )
                }
            }
        }
    }

    if (ui.qualityLabels.isNotEmpty()) {
        Box {
            PlayerControlPill(
                text = ui.activeQuality?.takeIf { it.isNotBlank() }
                    ?: stringResource(Res.string.desktop_quality),
                onClick = { onOpenMenuChange(OverlayMenu.QUALITY) },
            )
            DropdownMenu(
                expanded = openMenu == OverlayMenu.QUALITY,
                onDismissRequest = { onOpenMenuChange(OverlayMenu.NONE) },
            ) {
                ui.qualityLabels.forEach { q ->
                    val prefix = if (q == ui.activeQuality) "✓ " else ""
                    DropdownMenuItem(
                        text = { Text("$prefix$q") },
                        onClick = {
                            onOpenMenuChange(OverlayMenu.NONE)
                            onEvent(PlayerState.Event.QualitySelected(q, posMs))
                        },
                    )
                }
            }
        }
    }

    Box {
        PlayerControlPill(
            text = "${"%.2f".format(state.selectedSpeed).trimEnd('0').trimEnd('.')}×",
            onClick = { onOpenMenuChange(OverlayMenu.SPEED) },
        )
        DropdownMenu(
            expanded = openMenu == OverlayMenu.SPEED,
            onDismissRequest = { onOpenMenuChange(OverlayMenu.NONE) },
        ) {
            SPEED_PRESETS.forEach { preset ->
                val selected = abs(state.selectedSpeed - preset) < 0.05f
                val prefix = if (selected) "✓ " else ""
                DropdownMenuItem(
                    text = { Text("$prefix${"%.2f".format(preset)}×") },
                    onClick = {
                        onOpenMenuChange(OverlayMenu.NONE)
                        onEvent(PlayerState.Event.SpeedSelected(preset))
                    },
                )
            }
        }
    }

    PlayerOverlaySubtitlesMenu(
        state = state,
        posMs = posMs,
        expanded = openMenu == OverlayMenu.SUBTITLES,
        onExpand = { onOpenMenuChange(OverlayMenu.SUBTITLES) },
        onDismiss = { onOpenMenuChange(OverlayMenu.NONE) },
        onPickLocalSubtitle = onPickLocalSubtitle,
        onEvent = onEvent,
    )
}
