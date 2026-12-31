package su.afk.yummy.tv.feature.player.handler

import su.afk.yummy.tv.core.common.player.playerDisplayName
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.behavior.AllohaSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.delegate.PlayerPreferencesBinder
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.mapper.toPlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_toast_balancer_changed
import su.afk.yummy.tv.feature.player.resources.player_toast_dubbing_changed
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.activeQuality
import su.afk.yummy.tv.feature.player.utils.adaptiveLimitLabel
import su.afk.yummy.tv.feature.player.utils.adaptiveQualityActive
import su.afk.yummy.tv.feature.player.utils.displayedBalancerIndices
import su.afk.yummy.tv.feature.player.utils.globalDubbingNames
import su.afk.yummy.tv.feature.player.utils.isDreamerscastMaster
import su.afk.yummy.tv.feature.player.utils.preferredQualityForLabel
import su.afk.yummy.tv.feature.player.utils.qualityHeight
import su.afk.yummy.tv.feature.player.utils.streamQualities

/**
 * Обрабатывает переключение серий, озвучек, балансеров, качества и параметров воспроизведения.
 */
internal class PlayerEpisodeSwitchHandler(
    private val sourceSelectionHandler: PlayerSourceSelectionHandler,
    private val sourceStreamHandler: PlayerSourceStreamHandler,
    private val openSubtitlesHandler: PlayerOpenSubtitlesHandler,
    private val preferences: PlayerPreferencesBinder,
    private val displaySettings: PlayerDisplaySettingsHandler,
    private val allohaSource: AllohaSourceBehavior,
    private val defaultSource: DefaultSourceBehavior,
    private val strings: StringProvider,
    private val analytics: PlayerAnalytics,
    private val host: PlayerSourceHost,
    private val currentState: () -> PlayerState.State,
    private val updateState: (PlayerState.State.() -> PlayerState.State) -> Unit,
    private val emitEffect: (PlayerState.Effect) -> Unit,
    private val applySourceSelection: (
        state: PlayerState.State?,
        sourceScopeChanged: Boolean,
        resumeMode: PlayerStreamResumeMode,
    ) -> Unit,
    private val saveContinueTarget: (PlayerState.State) -> Unit,
    private val reloadStreamForced: () -> Unit,
) {
    fun onPrevEpisode() {
        openSubtitlesHandler.resetForNewEpisode(host)
        val state = currentState()
        analytics.eventPrevEpisode(state.animeId, animeName = state.animeTitle)
        applySourceSelection(
            sourceSelectionHandler.previousEpisode(state),
            false,
            PlayerStreamResumeMode.SelectedSourceOnly,
        )
    }

    fun onEpisodeSelected(number: String) {
        openSubtitlesHandler.resetForNewEpisode(host)
        val nextState = sourceSelectionHandler.selectEpisode(currentState(), number)
        applySourceSelection(nextState, true, PlayerStreamResumeMode.SelectedSourceOnly)
        nextState?.let(saveContinueTarget)
    }

    fun onNextEpisode(event: PlayerState.Event.NextEpisode) {
        val state = currentState()
        val nextInDubbing = sourceSelectionHandler.nextEpisode(state)
        // С кнопки управления и в конце серии в другую озвучку молча не уходим:
        // спрашиваем диалогом со списком источников.
        val asksForSource = event.source == PlayerNextEpisodeSource.Controls ||
            event.source == PlayerNextEpisodeSource.EpisodeEnd
        if (nextInDubbing == null && asksForSource) {
            emitEffect(
                PlayerState.Effect.ShowNextEpisodeUnavailable(
                    state.toPlayerNextEpisodeUnavailable(),
                ),
            )
            return
        }
        openSubtitlesHandler.resetForNewEpisode(host)
        analytics.eventNextEpisode(state, event.source)
        val nextState = nextInDubbing
            ?: sourceSelectionHandler.nextEpisodeInOtherDubbing(state)
        applySourceSelection(nextState, true, PlayerStreamResumeMode.SelectedSourceOnly)
        nextState?.let(saveContinueTarget)
    }

    fun onNextEpisodeSourceSelected(event: PlayerState.Event.NextEpisodeSourceSelected) {
        openSubtitlesHandler.resetForNewEpisode(host)
        val state = currentState()
        analytics.eventNextEpisode(state, PlayerNextEpisodeSource.UnavailableDialog)
        val nextState = sourceSelectionHandler.nextEpisodeFromSource(state, event.selection)
        applySourceSelection(nextState, true, PlayerStreamResumeMode.SelectedSourceOnly)
        saveContinueTarget(nextState)
    }

    // Сессии закрываются только при реальной смене источника: повторный выбор текущей
    // озвучки/балансера (handler вернул null) не должен рвать идущее воспроизведение.
    fun onDubbingSelected(event: PlayerState.Event.DubbingSelected) {
        val state = currentState()
        val nextState = sourceSelectionHandler.selectDubbing(
            state = state,
            index = event.index,
            currentPosMs = event.currentPosMs,
        )
        if (nextState == null) {
            reselectCurrentDubbing(event.index, event.currentPosMs)
        } else {
            analytics.eventDubbingSelected(
                state = state,
                index = event.index,
                positionMs = event.currentPosMs,
            )
            emitEffect(
                PlayerState.Effect.ShowToast(
                    strings.getString(Res.string.player_toast_dubbing_changed, activeDubbingName(nextState)),
                ),
            )
            applySourceSelection(nextState, true, PlayerStreamResumeMode.PreserveCurrent)
        }
    }

    fun onBalancerSelected(event: PlayerState.Event.BalancerSelected) {
        val state = currentState()
        val balancerIndex = displayedBalancerIndices(state).getOrNull(event.index)
        val nextState = balancerIndex?.let { idx ->
            sourceSelectionHandler.selectBalancer(
                state = state,
                index = idx,
                currentPosMs = event.currentPosMs,
            )
        }
        if (balancerIndex != null && nextState != null) {
            analytics.eventBalancerSelected(
                state = state,
                index = balancerIndex,
                positionMs = event.currentPosMs,
            )
            emitEffect(
                PlayerState.Effect.ShowToast(
                    strings.getString(
                        Res.string.player_toast_balancer_changed,
                        activeBalancerName(nextState).playerDisplayName(),
                    ),
                ),
            )
            applySourceSelection(nextState, true, PlayerStreamResumeMode.PreserveCurrent)
        }
    }

    fun onQualitySelected(
        quality: String,
        currentPosMs: Long,
        auto: Boolean,
    ) {
        val state = currentState()
        val pinCurrent = !auto && state.streamUrl.isDreamerscastMaster() && adaptiveQualityActive(state)
        val shouldApply = (pinCurrent || quality != activeQuality(state)) &&
            (!auto || adaptiveQualityActive(state))
        if (!shouldApply) return
        analytics.eventQualitySelected(state.animeId, quality, animeName = state.animeTitle)
        val position = currentPosMs.coerceAtLeast(0L)
        analytics.debugLog {
            "Quality selected ${activeQuality(state)} -> $quality auto=$auto positionMs=$position"
        }
        allohaSource.onQualitySelected(quality)
        updateState {
            copy(
                selectedQuality = quality,
                resumeFromMs = position,
                playbackPositionMs = position,
                manualQualityEpisode = if (auto) manualQualityEpisode else activeEpisode(currentState()),
            )
        }
    }

    fun onAdaptiveQualityLimitSelected(event: PlayerState.Event.AdaptiveQualityLimitSelected) {
        preferredQualityForLabel(event.quality)?.let { limit ->
            preferences.setAdaptiveLimit(host, limit)
            // Текущее качество выше нового лимита: понижаем сразу, а не при следующей оценке.
            val state = currentState()
            val ceiling = limit.height ?: QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT
            val active = activeQuality(state)
            val target = adaptiveLimitLabel(streamQualities(state).keys, ceiling)
            if (target != null && (active?.qualityHeight() ?: 0) > ceiling) {
                onQualitySelected(target, event.currentPosMs, auto = true)
            } else {
                raiseMasterCeiling(state, ceiling, event.currentPosMs)
            }
        }
    }

    fun onAdaptiveQualityLimitBestSelected() {
        preferences.setAdaptiveLimit(host, PreferredVideoQuality.BEST)
        val state = currentState()
        raiseMasterCeiling(
            state,
            QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT,
            state.playbackPositionMs,
        )
    }

    fun onSpeedSelected(rawSpeed: Float) {
        val state = currentState()
        val speed = rawSpeed.coerceAtLeast(0.1f)
        if (speed == state.selectedSpeed) return
        analytics.eventSpeedSelected(state.animeId, speed, animeName = state.animeTitle)
        updateState { copy(selectedSpeed = speed) }
        preferences.savePlaybackSpeed(host, speed)
    }

    fun onResizeModeSelected(event: PlayerState.Event.ResizeModeSelected) {
        val state = currentState()
        if (event.mode == state.resizeMode) return
        analytics.eventResizeModeSelected(state.animeId, event.mode, animeName = state.animeTitle)
        displaySettings.selectResizeMode(host, event.mode)
    }

    /**
     * В адаптивном master выбранное качество — только потолок для ABR, поток не пересоздаётся. Пользователь
     * поднял лимит — поднимаем потолок сразу, а не ждём, пока адаптация сама решит повысить (это десятки секунд).
     */
    private fun raiseMasterCeiling(
        state: PlayerState.State,
        ceiling: Int,
        positionMs: Long,
    ) {
        if (!adaptiveQualityActive(state)) return
        val qualities = streamQualities(state)
        if (!state.streamUrl.isDreamerscastMaster()) return
        val target = adaptiveLimitLabel(qualities.keys, ceiling) ?: return
        if ((target.qualityHeight() ?: 0) > (activeQuality(state)?.qualityHeight() ?: 0)) {
            onQualitySelected(target, positionMs, auto = true)
        }
    }

    /**
     * Повторный выбор текущей озвучки: источник с выбором пользователя («Поиск торрента») показывает его заново,
     * остальные источники продолжают воспроизведение без разрыва.
     */
    private fun reselectCurrentDubbing(
        index: Int,
        currentPosMs: Long,
    ) {
        val state = currentState()
        if (globalDubbingNames(state).getOrNull(index) != activeDubbingName(state)) return
        if (!sourceStreamHandler.forgetSourceSelection(activeIframeUrl(state))) return
        val position = currentPosMs.coerceAtLeast(0L)
        defaultSource.reset()
        updateState { copy(resumeFromMs = position, playbackPositionMs = position, retryKey = retryKey + 1) }
        reloadStreamForced()
    }
}
