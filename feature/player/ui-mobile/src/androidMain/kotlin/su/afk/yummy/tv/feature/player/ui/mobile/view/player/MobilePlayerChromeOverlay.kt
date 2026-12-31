package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import android.app.Activity
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBufferingIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.pip.MobilePlayerPipController
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerCenterControls
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerEpisodesStrip
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerTopBar

@Composable
internal fun BoxScope.MobilePlayerChromeOverlay(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    player: Player,
    activity: Activity?,
    progress: PlayerPlaybackProgressState,
    seekController: PlayerSeekController,
    episodeEnd: PlayerEpisodeEndController,
    overlay: MobilePlayerOverlayController,
    wantsPlay: Boolean,
    locked: Boolean,
    isInPictureInPictureMode: Boolean,
    tutorialBlocksPlayback: Boolean,
    bufferingVisible: Boolean,
    episodesHandleVisible: Boolean,
    episodesExpanded: Boolean,
    episodesStripVisible: Boolean,
    onEpisodesExpandedChange: (Boolean) -> Unit,
    onOpenSettingsPage: (MobilePlayerSettingsPage) -> Unit,
    onOpenTrackSheet: () -> Unit,
    onOpenOrientationSheet: () -> Unit,
    onLock: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    val chromeVisible = overlay.visible && !locked && !isInPictureInPictureMode && !tutorialBlocksPlayback
    MobilePlayerTopBar(
        title = state.animeTitle,
        episode = ui.activeEpisode,
        dubbing = ui.activeDubbingLabel,
        playerName = ui.activeBalancerLabel,
        isDownloaded = ui.isDownloaded,
        episodeFlags = ui.activeEpisodeFlags,
        onBack = {
            if (activity == null || !MobilePlayerPipController.enterOnBack(activity)) {
                onEvent(PlayerState.Event.Back)
            }
        },
        visible = chromeVisible,
    )

    if (chromeVisible) {
        MobilePlayerCenterControls(
            wantsPlay = wantsPlay,
            hasPrevEpisode = ui.hasPrevEpisode,
            onPlayPause = {
                if (wantsPlay) player.pause() else player.play()
                overlay.show()
            },
            onPrevEpisode = { onEvent(PlayerState.Event.PrevEpisode) },
            onNextEpisode = episodeEnd::requestNextEpisodeFromControls,
            loading = bufferingVisible,
            modifier = Modifier.align(Alignment.Center),
        )
    }

    // Поверх жестов и кнопок: иначе тёмная подложка play/pause гасит индикатор.
    PlayerBufferingIndicator(
        visible = bufferingVisible,
        modifier = Modifier.align(Alignment.Center),
    )

    MobilePlayerOverlay(
        modifier = Modifier.align(Alignment.BottomCenter),
        visible = chromeVisible,
        progress = progress,
        openingStartMs = ui.activeSkips.opening?.startMs?.takeIf { state.showOpeningOnTimeline },
        openingEndMs = ui.activeSkips.opening?.endMs?.takeIf { state.showOpeningOnTimeline },
        onSeekChange = { value ->
            progress.isSeeking = true
            progress.seekProgress = value
            overlay.visible = true
            overlay.cancelHide()
        },
        onSeekFinished = {
            val duration = progress.duration
            if (duration > 0) {
                val newPosition = (progress.seekProgress * duration).toLong().coerceIn(0L, duration)
                seekController.seekTo(newPosition)
            }
            progress.isSeeking = false
            overlay.show()
        },
        showQuality = ui.qualityLabels.isNotEmpty(),
        onQuality = { onOpenSettingsPage(MobilePlayerSettingsPage.Quality) },
        onSpeed = { onOpenSettingsPage(MobilePlayerSettingsPage.Speed) },
        onDubbing = onOpenTrackSheet,
        onOrientation = onOpenOrientationSheet,
        onLock = onLock,
        onSettings = { onOpenSettingsPage(MobilePlayerSettingsPage.Root) },
        episodesAvailable = episodesHandleVisible,
        episodesExpanded = episodesExpanded,
        episodesStripVisible = episodesStripVisible,
        onEpisodesExpandedChange = { expanded ->
            onEpisodesExpandedChange(expanded)
            if (expanded) overlay.cancelHide() else overlay.show()
        },
        episodesStrip = {
            MobilePlayerEpisodesStrip(
                episodes = ui.episodes,
                currentEpisodeIndex = ui.currentEpisodeIndex,
                animeId = state.animeId,
                posterUrl = state.posterUrl,
                onEpisodeSelected = { number ->
                    onEpisodesExpandedChange(false)
                    onEvent(PlayerState.Event.EpisodeSelected(number))
                    overlay.show()
                },
            )
        },
    )
}
