package su.afk.yummy.tv.feature.details.ui.mobile.collections

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileCollectionCard
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterGrid
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileStateContent
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.details.collections.CollectionsState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_collections_button
@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CollectionsMobileScreenDefaultPreview() = ScreenPreviewTheme {
    CollectionsMobileScreen(CollectionsState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun CollectionsMobileScreenLoadingPreview() = ScreenPreviewTheme {
    CollectionsMobileScreen(CollectionsState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun CollectionsMobileScreenErrorPreview() = ScreenPreviewTheme {
    CollectionsMobileScreen(
        CollectionsState.State(
            isLoading = false,
            error = UiText.Failure(IOException()),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CollectionsMobileScreen(
    state: CollectionsState.State,
    effect: Flow<CollectionsState.Effect>,
    onEvent: (CollectionsState.Event) -> Unit,
) {
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.details_collections_button),
                onBack = { onEvent(CollectionsState.Event.BackSelected) },
            )
        },
    ) {
        MobileStateContent(
            isLoading = state.isLoading,
            error = state.error?.asString(),
            onRetry = { onEvent(CollectionsState.Event.RetrySelected) },
            empty = state.collections.isEmpty() && !state.isLoading,
        ) {
            MobilePosterGrid(
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.navigationBarsPadding(),
                minCellWidth = 300.dp,
            ) {
                items(state.collections, key = { lazyKey("collection", it.id) }) { item ->
                    MobileCollectionCard(
                        title = item.title,
                        posterUrls = item.posterUrls.ifEmpty { listOfNotNull(item.posterUrl) },
                        badge = {
                            CollectionStatBadges(
                                likes = item.likes,
                                views = item.views,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                            )
                        },
                        onClick = { onEvent(CollectionsState.Event.CollectionSelected(item.id)) },
                    )
                }
            }
        }
    }
}
