package su.afk.yummy.tv.feature.details.ui.mobile.viewingorder

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.dimensions.MobilePosterGridHorizontalPadding
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileStateContent
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.details.ui.mobile.viewingorder.view.ViewingOrderTimelineRow
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_mobile_title_universe
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderState

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ViewingOrderMobileScreenDefaultPreview() = ScreenPreviewTheme {
    ViewingOrderMobileScreen(ViewingOrderState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun ViewingOrderMobileScreenLoadingPreview() = ScreenPreviewTheme {
    ViewingOrderMobileScreen(ViewingOrderState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun ViewingOrderMobileScreenErrorPreview() = ScreenPreviewTheme {
    ViewingOrderMobileScreen(
        ViewingOrderState.State(
            isLoading = false,
            error = UiText.ComposeRes(Res.string.details_load_error)
        ), emptyFlow()
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ViewingOrderMobileScreen(

    state: ViewingOrderState.State,
    effect: Flow<ViewingOrderState.Effect>,
    onEvent: (ViewingOrderState.Event) -> Unit,

    ) {
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.details_mobile_title_universe),
                onBack = { onEvent(ViewingOrderState.Event.BackSelected) },
            )
        },
        contentModifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        MobileStateContent(
            isLoading = state.isLoading,
            error = state.error?.asString(),
            empty = state.items.isEmpty() && !state.isLoading,
        ) {
            val currentIndex = state.items.indexOfFirst { it.animeId == state.currentAnimeId }.coerceAtLeast(0)
            val listState = rememberLazyListState()
            LaunchedEffect(state.items.isNotEmpty()) {
                if (state.items.isNotEmpty()) listState.scrollToItem(currentIndex)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = MobilePosterGridHorizontalPadding, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(TimelineRowGap),
            ) {
                itemsIndexed(state.items, key = { index, item -> lazyKey("viewingorder", "${item.animeId}:$index", index) }) { index, item ->
                    ViewingOrderTimelineRow(
                        index = index,
                        currentIndex = currentIndex,
                        count = state.items.size,
                        item = item,
                        gap = TimelineRowGap,
                        onClick = { onEvent(ViewingOrderState.Event.AnimeSelected(item.animeId)) },
                    )
                }
            }
        }
    }
}

private val TimelineRowGap = 12.dp
