package su.afk.yummy.tv.feature.details.ui.tv.viewingorder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_viewing_order_empty
import su.afk.yummy.tv.feature.details.ui.tv.viewingorder.view.ViewingOrderRow
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderState

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ViewingOrderTvScreenDefaultPreview() = ScreenPreviewTheme {
    ViewingOrderTvScreen(ViewingOrderState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(
    name = "Loading",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
private fun ViewingOrderTvScreenLoadingPreview() = ScreenPreviewTheme {
    ViewingOrderTvScreen(ViewingOrderState.State(isLoading = true), emptyFlow()) {}
}

@Preview(
    name = "Error",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ViewingOrderTvScreenErrorPreview() = ScreenPreviewTheme {
    ViewingOrderTvScreen(
        ViewingOrderState.State(
            isLoading = false,
            error = UiText.ComposeRes(Res.string.details_load_error),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ViewingOrderTvScreen(
    state: ViewingOrderState.State,
    effect: Flow<ViewingOrderState.Effect>,
    onEvent: (ViewingOrderState.Event) -> Unit,
) {
    BackHandler { onEvent(ViewingOrderState.Event.BackSelected) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            state.isLoading -> TvLoadingScreen()

            state.error != null -> TvStateMessage(
                title = state.error?.asString().orEmpty(),
                icon = Icons.Filled.Warning,
                onRetry = { onEvent(ViewingOrderState.Event.RetrySelected) },
            )

            state.items.isEmpty() -> TvStateMessage(
                title = stringResource(Res.string.details_viewing_order_empty),
                icon = Icons.Outlined.FormatListNumbered,
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = TvScreenPadding.Vertical,
                    bottom = TvScreenPadding.Vertical,
                ),
            ) {
                item {
                    ViewingOrderRow(
                        items = state.items,
                        currentAnimeId = state.currentAnimeId,
                        onAnimeSelected = { id -> onEvent(ViewingOrderState.Event.AnimeSelected(id)) },
                    )
                }
            }
        }
    }
}
