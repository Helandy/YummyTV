package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_exit
import su.afk.yummy.tv.feature.player.resources.player_watch_again
import su.afk.yummy.tv.feature.player.resources.player_watch_next
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.utils.hasOtherSource
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isVisible
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePrimaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePromptSubtitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePromptTitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodePromptTitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailablePrimaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableSecondaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableSubtitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableTitle
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerEndPrompt
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerNextEpisodeSourcesPrompt

@Composable
internal fun BoxScope.IosPlayerEndPromptsOverlay(
    ui: PlayerPlaybackUiState,
    endFlow: PlayerEndFlowState,
    episodeEnd: PlayerEpisodeEndController,
    tutorialBlocksPlayback: Boolean,
    onWatchAgain: () -> Unit,
    onExit: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    if (tutorialBlocksPlayback) return

    if (endFlow.nextEpisodePrompt.isVisible && ui.hasNextEpisode) {
        MobilePlayerEndPrompt(
            title = playerNextEpisodePromptTitle(endFlow.nextEpisodePrompt),
            primaryLabel = stringResource(Res.string.player_watch_next),
            secondaryLabel = stringResource(Res.string.player_watch_again),
            onPrimary = episodeEnd::playNextEpisode,
            onSecondary = onWatchAgain,
            tertiaryLabel = stringResource(Res.string.player_exit),
            onTertiary = onExit,
            modifier = Modifier.align(Alignment.Center),
        )
    }

    val finalAction = endFlow.finalEpisodeActionPrompt
    if (finalAction != null) {
        val managesSubscriptions = finalAction == PlayerFinalEpisodeAction.ManageSubscriptions
        MobilePlayerEndPrompt(
            title = playerFinalEpisodePromptTitle(finalAction, ui.activeEpisode),
            subtitle = playerFinalEpisodePromptSubtitle(finalAction),
            primaryLabel = playerFinalEpisodePrimaryLabel(finalAction),
            secondaryLabel = stringResource(Res.string.player_watch_again),
            onPrimary = {
                if (managesSubscriptions) {
                    episodeEnd.manageSubscriptions()
                } else {
                    episodeEnd.rateTitle()
                }
            },
            onSecondary = onWatchAgain,
            tertiaryLabel = stringResource(Res.string.player_exit),
            onTertiary = onExit,
            modifier = Modifier.align(Alignment.Center),
        )
    }

    val unavailable = endFlow.nextEpisodeUnavailable ?: return
    if (unavailable.hasOtherSource) {
        MobilePlayerNextEpisodeSourcesPrompt(
            title = playerNextEpisodeUnavailableTitle(unavailable),
            subtitle = playerNextEpisodeUnavailableSubtitle(unavailable),
            options = unavailable.options,
            onSelect = { option ->
                endFlow.nextEpisodeUnavailable = null
                onEvent(PlayerState.Event.NextEpisodeSourceSelected(option.selection))
            },
            onCancel = { endFlow.nextEpisodeUnavailable = null },
            modifier = Modifier.align(Alignment.Center),
        )
    } else {
        MobilePlayerEndPrompt(
            title = playerNextEpisodeUnavailableTitle(unavailable),
            subtitle = playerNextEpisodeUnavailableSubtitle(unavailable),
            primaryLabel = playerNextEpisodeUnavailablePrimaryLabel(unavailable),
            secondaryLabel = playerNextEpisodeUnavailableSecondaryLabel(unavailable),
            onPrimary = {
                endFlow.nextEpisodeUnavailable = null
                if (unavailable.canSubscribe) episodeEnd.manageSubscriptions()
            },
            onSecondary = { endFlow.nextEpisodeUnavailable = null },
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
