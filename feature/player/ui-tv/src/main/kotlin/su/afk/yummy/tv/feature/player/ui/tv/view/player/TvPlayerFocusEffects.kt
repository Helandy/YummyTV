package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isVisible
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanel
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.utils.toPlayerControlFocusTarget

/**
 * Управление фокусом TV-плеера. Приоритет: следующий эпизод -> финальное действие ->
 * контролы (внешняя цель -> возврат из панели -> play) -> скрытый оверлей. Заявка [skipFocusRequested]
 * от авто-скипа отдаёт фокус «Пропустить» вместо play.
 * Каждая панель получает фокус своим отдельным LaunchedEffect.
 */
@Composable
internal fun TvPlayerFocusEffects(
    focus: TvPlayerFocusRequesters,
    panels: TvPlayerPanelsState,
    prompts: PlayerEndFlowState,
    controllerVisible: Boolean,
    recoveryHintVisible: Boolean,
    tutorialActive: Boolean = false,
    restoreControlFocusTarget: PlayerControlFocusTarget?,
    skipFocusRequested: Boolean = false,
    onSkipFocusHandled: () -> Unit = {},
    onControlFocusRestored: () -> Unit,
) {
    val currentOnControlFocusRestored by rememberUpdatedState(onControlFocusRestored)
    val currentSkipFocusRequested by rememberUpdatedState(skipFocusRequested)
    val currentOnSkipFocusHandled by rememberUpdatedState(onSkipFocusHandled)

    fun requestPanelReturnFocus(): Boolean {
        val target = panels.pendingReturnFocusTarget ?: return false
        val restored = focus.requestControl(target.toPlayerControlFocusTarget())
        if (restored) panels.pendingReturnFocusTarget = null
        return restored
    }

    LaunchedEffect(
        controllerVisible,
        panels.activePanel,
        prompts.nextEpisodePrompt.isVisible,
        prompts.finalEpisodeActionPrompt,
        prompts.nextEpisodeUnavailable,
        recoveryHintVisible,
        tutorialActive,
        restoreControlFocusTarget,
    ) {
        applyTvPlayerFocus(
            focus = focus,
            panels = panels,
            prompts = prompts,
            controllerVisible = controllerVisible,
            recoveryHintVisible = recoveryHintVisible,
            tutorialActive = tutorialActive,
            restoreControlFocusTarget = restoreControlFocusTarget,
            skipFocusOwnsFocus = currentSkipFocusRequested,
            requestPanelReturnFocus = ::requestPanelReturnFocus,
            onControlFocusRestored = currentOnControlFocusRestored,
        )
    }

    LaunchedEffect(skipFocusRequested, controllerVisible) {
        if (!skipFocusRequested || !controllerVisible) return@LaunchedEffect
        if (!panels.isAnyOpen && !prompts.anyVisible && !tutorialActive) {
            requestFocusUntilTimeout(focus.skip)
        }
        currentOnSkipFocusHandled()
    }

    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.Quality), focus.selectedQuality)
    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.Dubbing), focus.selectedDubbing)
    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.Balancer), focus.selectedBalancer)
    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.Episodes), focus.selectedEpisodes)
    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.PlayerSettings), focus.selectedPlayerSettings)
    TvPlayerPanelFocusEffect(panels.isOpen(TvPlayerPanel.Alloha), focus.selectedAlloha)
}

@Composable
private fun TvPlayerPanelFocusEffect(
    isOpen: Boolean,
    focusRequester: FocusRequester,
) {
    LaunchedEffect(isOpen) {
        if (isOpen) requestFocusUntilTimeout(focusRequester)
    }
}

private suspend fun applyTvPlayerFocus(
    focus: TvPlayerFocusRequesters,
    panels: TvPlayerPanelsState,
    prompts: PlayerEndFlowState,
    controllerVisible: Boolean,
    recoveryHintVisible: Boolean,
    tutorialActive: Boolean,
    restoreControlFocusTarget: PlayerControlFocusTarget?,
    skipFocusOwnsFocus: Boolean,
    requestPanelReturnFocus: () -> Boolean,
    onControlFocusRestored: () -> Unit,
) {
    // Пока открыто обучение, фокус целиком принадлежит его собственной кнопке —
    // не перехватываем его обратно на плеер, иначе DPAD в оверлее обучения
    // случайно уводит фокус на панель управления под ним.
    when {
        tutorialActive -> Unit
        // Хинт восстановления сам запрашивает фокус на свои кнопки — не перехватываем
        recoveryHintVisible -> Unit
        prompts.nextEpisodeUnavailable != null -> requestFocusUntilTimeout(focus.nextEpisodeUnavailable)
        prompts.nextEpisodePrompt.isVisible -> requestFocusUntilTimeout(focus.nextEpisode)
        prompts.finalEpisodeActionPrompt != null -> requestFocusUntilTimeout(focus.finalEpisodeAction)
        controllerVisible && !panels.isAnyOpen -> {
            // Заявку на «Пропустить» исполняет отдельный эффект; play не запрашиваем, чтобы его не перебить.
            // Контролы могли только что появиться — вся цепочка повторяется по кадрам, пока
            // какая-то цель не возьмёт фокус.
            requestFocusUntilTimeout {
                val restoredExternalTarget = restoreControlFocusTarget?.let { target ->
                    focus.requestControl(target).also { restored ->
                        if (restored) onControlFocusRestored()
                    }
                } ?: false
                restoredExternalTarget ||
                    requestPanelReturnFocus() ||
                    skipFocusOwnsFocus ||
                    focus.play.requestFocus()
            }
        }

        !controllerVisible -> requestFocusUntilTimeout(focus.overlay)
    }
}
