package su.afk.yummy.tv.feature.watchlater.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.motion.listItemMotion
import su.afk.yummy.tv.feature.watchlater.WatchLaterState
import su.afk.yummy.tv.feature.watchlater.ui.mobile.resources.Res
import su.afk.yummy.tv.feature.watchlater.ui.mobile.resources.watch_later_empty
import su.afk.yummy.tv.feature.watchlater.ui.mobile.resources.watch_later_title
import su.afk.yummy.tv.feature.watchlater.ui.mobile.view.WatchLaterMobileCard

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WatchLaterMobileScreen(
    state: WatchLaterState.State,
    effect: Flow<WatchLaterState.Effect>,
    onEvent: (WatchLaterState.Event) -> Unit,
) {
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.watch_later_title),
                onBack = { onEvent(WatchLaterState.Event.BackSelected) },
            )
        },
    ) {
        if (state.items.isEmpty()) {
            MobileMessage(
                title = stringResource(Res.string.watch_later_empty),
                icon = Icons.Outlined.BookmarkBorder,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = MobileBottomBarDefaults.contentBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.items, key = { "${it.animeId}_${it.episode}" }) { item ->
                    WatchLaterMobileCard(
                        item = item,
                        modifier = listItemMotion(),
                        onClick = {
                            onEvent(
                                WatchLaterState.Event.ItemSelected(item.animeId, item.episode),
                            )
                        },
                        onRemove = {
                            onEvent(
                                WatchLaterState.Event.RemoveSelected(item.animeId, item.episode),
                            )
                        },
                    )
                }
            }
        }
    }
}
