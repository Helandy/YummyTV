package su.afk.yummy.tv.feature.details.ui.mobile.episodes.dubbings

import androidx.compose.foundation.lazy.rememberLazyListState
import su.afk.yummy.tv.core.designsystem.components.ScrollToTopOnChange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.BalancerDialog
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.dubbings.view.EpisodeDubbingMobileRow
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_subscriptions_empty
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun EpisodeDubbingsMobileScreenDefaultPreview() = ScreenPreviewTheme {
    EpisodeDubbingsMobileScreen(EpisodeDubbingsState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun EpisodeDubbingsMobileScreenLoadingPreview() = ScreenPreviewTheme {
    EpisodeDubbingsMobileScreen(EpisodeDubbingsState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun EpisodeDubbingsMobileScreenErrorPreview() = ScreenPreviewTheme {
    EpisodeDubbingsMobileScreen(
        EpisodeDubbingsState.State(
            isLoading = false,
            error = UiText.ComposeRes(Res.string.details_load_error)
        ), emptyFlow()
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun EpisodeDubbingsMobileScreen(
    state: EpisodeDubbingsState.State,
    effect: Flow<EpisodeDubbingsState.Effect>,
    onEvent: (EpisodeDubbingsState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    ScrollToTopOnChange(order = state.dubbings.map { it.name }, state = listState)
    BaseBottomSheet(
        onDismissRequest = { onEvent(EpisodeDubbingsState.Event.BackSelected) },
        title = stringResource(
            Res.string.details_episode_number,
            state.episode
        ),
    ) {
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                YummyLoadingIndicator()
            }

            state.error != null -> MobileMessage(
                title = state.error?.asString().orEmpty(),
                icon = Icons.Filled.Warning,
                actionLabel = androidStringResource(CoreR.string.common_retry),
                onAction = { onEvent(EpisodeDubbingsState.Event.RetrySelected) },
                fillMaxSize = false,
            )

            state.dubbings.isEmpty() -> MobileMessage(
                title = stringResource(Res.string.details_subscriptions_empty),
                fillMaxSize = false,
            )

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.dubbings, key = { it.name }) { dubbing ->
                    EpisodeDubbingMobileRow(
                        dubbing = dubbing,
                        onStarClick = { onEvent(EpisodeDubbingsState.Event.DubbingStarToggled(dubbing.name)) },
                        onClick = {
                            onEvent(EpisodeDubbingsState.Event.DubbingSelected(dubbing.name))
                        },
                    )
                }
            }
        }
    }

    state.pendingBalancerSelection?.let { picker ->
        BalancerDialog(
            picker = picker,
            onConfirmed = { onEvent(EpisodeDubbingsState.Event.BalancerConfirmed(it)) },
            onStarClick = { onEvent(EpisodeDubbingsState.Event.BalancerStarToggled(it)) },
            onDismiss = { onEvent(EpisodeDubbingsState.Event.BalancerPickerDismissed) },
        )
    }
}
