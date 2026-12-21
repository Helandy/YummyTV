package su.afk.yummy.tv.feature.details.ui.tv.episodes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.EpisodeActionsTvDialog
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.EpisodeDubbingPickerOverlay
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.EpisodesSection
import su.afk.yummy.tv.feature.details.ui.tv.view.common.BalancerPickerOverlay

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun EpisodesTvScreenDefaultPreview() = ScreenPreviewTheme {
    EpisodesTvScreen(EpisodesState.State(), emptyFlow()) {}
}

@Composable
fun EpisodesTvScreen(
    state: EpisodesState.State,
    effect: Flow<EpisodesState.Effect>,
    /** Встроен вкладкой в упрощённую деталку: без своего «Назад», фона и заголовка. */
    embedded: Boolean = false,
    onEvent: (EpisodesState.Event) -> Unit,
) {
    var restoreEpisodesFocusRequest by remember { mutableIntStateOf(0) }
    fun dismissBalancerPicker() {
        onEvent(EpisodesState.Event.BalancerPickerDismissed)
        restoreEpisodesFocusRequest += 1
    }

    val episodeAction = state.pendingEpisodeAction
    fun dismissEpisodeActions() {
        onEvent(EpisodesState.Event.EpisodeActionsDismissed)
        restoreEpisodesFocusRequest += 1
    }

    val balancerPicker = state.pendingBalancerSelection
    val dubbingPicker = state.pendingEpisodeDubbingSelection
    fun dismissDubbingPicker() {
        onEvent(EpisodesState.Event.EpisodeDubbingPickerDismissed)
        restoreEpisodesFocusRequest += 1
    }

    fun handleBack() {
        if (episodeAction != null) {
            dismissEpisodeActions()
        } else if (dubbingPicker != null) {
            dismissDubbingPicker()
        } else if (balancerPicker != null) {
            dismissBalancerPicker()
        } else if (!embedded) {
            onEvent(EpisodesState.Event.BackSelected)
        }
    }
    val hasOverlay = episodeAction != null || dubbingPicker != null || balancerPicker != null

    // «Назад» — только через BackHandler. Ловить Key.Back в onPreviewKeyEvent нельзя: при
    // predictive back система отдаёт KeyUp в OnBackInvokedCallback мимо view-дерева, и одно
    // нажатие срабатывает дважды — закрывается и экран серий, и деталка под ним.
    // Escape системой как «назад» не обрабатывается, его ловим сами.
    // Встроенный экран закрывает «Назад» только свои оверлеи — сам экран живёт внутри деталки.
    BackHandler(enabled = !embedded || hasOverlay) { handleBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.key != Key.Escape || (embedded && !hasOverlay)) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) handleBack()
                true
            }
            .then(if (embedded) Modifier else Modifier.background(MaterialTheme.colorScheme.background)),
    ) {
        EpisodesSection(
            state = state.videosState,
            animeId = state.animeId,
            episodeGroups = state.visibleEpisodeGroups,
            episodeRanges = state.episodeRanges,
            watchFilter = state.watchFilter,
            onWatchFilterSelected = { onEvent(EpisodesState.Event.WatchFilterSelected(it)) },
            bestDubbing = state.bestDubbing,
            watchProgress = state.watchProgress,
            restoreFocusRequest = restoreEpisodesFocusRequest,
            episodeInfo = state.episodeInfo,
            episodeFlags = state.episodeFlags,
            onVideoSelected = { video -> onEvent(EpisodesState.Event.EpisodeSelected(video)) },
            onVideoLongPressed = { videos ->
                onEvent(EpisodesState.Event.EpisodeActionsRequested(videos))
            },
            onRetry = { onEvent(EpisodesState.Event.RetryVideosSelected) },
        )

        if (balancerPicker != null) {
            BalancerPickerOverlay(
                picker = balancerPicker,
                onConfirmed = { option ->
                    onEvent(EpisodesState.Event.BalancerConfirmed(option.video))
                },
                onStarToggled = { option ->
                    onEvent(EpisodesState.Event.BalancerStarToggled(option.playerName))
                },
                onDismiss = ::dismissBalancerPicker,
            )
        }
        if (episodeAction != null) {
            EpisodeActionsTvDialog(
                action = episodeAction,
                onToggleWatched = {
                    onEvent(EpisodesState.Event.EpisodeWatchedToggled)
                    restoreEpisodesFocusRequest += 1
                },
                onClearWatched = {
                    onEvent(EpisodesState.Event.EpisodeWatchedCleared)
                    restoreEpisodesFocusRequest += 1
                },
                onToggleWatchedUpTo = {
                    onEvent(
                        EpisodesState.Event.EpisodesWatchedUpToChanged(
                            watched = !episodeAction.isWatched,
                        ),
                    )
                    restoreEpisodesFocusRequest += 1
                },
                onDismiss = ::dismissEpisodeActions,
            )
        }
        if (dubbingPicker != null) {
            EpisodeDubbingPickerOverlay(
                selection = dubbingPicker,
                onSelected = { option ->
                    onEvent(EpisodesState.Event.EpisodeDubbingSelected(option.video))
                },
                onStarToggled = { option ->
                    onEvent(EpisodesState.Event.DubbingStarToggled(option.item.name))
                },
                onDismiss = ::dismissDubbingPicker,
            )
        }
    }
}
