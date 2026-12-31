package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.player.PlayerSkipSegment
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerAutoSkipEffect
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerEndPromptCountdownEffect
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController

internal fun resolveIosActiveSkip(
    opening: PlayerSkipSegment?,
    ending: PlayerSkipSegment?,
    pos: Long,
): PlayerActiveSkip? = when {
    opening != null && pos in opening.startMs until opening.endMs ->
        PlayerActiveSkip(key = "opening:${opening.startMs}", type = PlayerSkipType.Opening, segment = opening)

    ending != null && pos in ending.startMs until ending.endMs ->
        PlayerActiveSkip(key = "ending:${ending.startMs}", type = PlayerSkipType.Ending, segment = ending)

    else -> null
}

@Composable
internal fun IosPlayerSkipAndEndEffects(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    engine: IosAvPlayerEngine,
    progress: PlayerPlaybackProgressState,
    skipUi: PlayerSkipUiState,
    endFlow: PlayerEndFlowState,
    episodeEnd: PlayerEpisodeEndController,
    overlayController: MobilePlayerOverlayController,
    activeSkip: PlayerActiveSkip?,
    playbackShouldPlay: Boolean,
    anySheetOpen: Boolean,
    locked: Boolean,
) {
    PlayerAutoSkipEffect(
        activeSkip = activeSkip,
        autoSkipOpeningsEndings = state.autoSkipOpeningsEndings,
        delaySeconds = state.autoSkipDelaySeconds,
        isPlaying = playbackShouldPlay && !anySheetOpen && !progress.isSeeking,
        skipUi = skipUi,
        onSkipActiveSegment = {
            activeSkip?.let { skip ->
                engine.seekTo(skip.segment.endMs)
                progress.currentPosition = skip.segment.endMs
            }
        },
        onActivated = {
            if (!locked) overlayController.show()
        },
    )

    PlayerEndPromptCountdownEffect(
        promptState = endFlow.nextEpisodePrompt,
        contentKey = ui.activeIframeUrl,
        onPromptStateChange = { endFlow.nextEpisodePrompt = it },
        onFinished = episodeEnd::playNextEpisode,
    )
}
