package su.afk.yummy.tv.feature.home.ui.tv.view.row

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.tv.TvCollectionCard
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.utils.newEpisodeBadge
import su.afk.yummy.tv.feature.home.ui.tv.utils.newEpisodeSubtitle
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeFeedCard

@Composable
internal fun HomeSectionItemCard(
    item: HomeFeedItem,
    index: Int,
    rowKey: String,
    showYear: Boolean,
    collectionCardWidth: Dp,
    focusedCardScale: Float,
    focusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val collection = item.collection
    if (collection != null) {
        TvCollectionCard(
            title = item.title,
            posterUrls = collection.posterUrls,
            onClick = onClick,
            onFocused = onFocused,
            badge = {
                CollectionStatBadges(
                    likes = collection.likes,
                    views = collection.views,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
            },
            modifier = Modifier
                .width(collectionCardWidth)
                .focusRequester(focusRequester)
                .focusProperties {
                    if (index == 0) mainMenuFocusRequester?.let { left = it }
                    upFocusRequester?.let { up = it }
                    downFocusRequester?.let { down = it }
                },
        )
        return
    }
    HomeFeedCard(
        modifier = Modifier.focusRequester(focusRequester),
        item = item,
        showYear = showYear,
        subtitle = item.newEpisodeSubtitle(),
        badge = item.newEpisodeBadge(),
        onClick = onClick,
        onLongClick = onLongClick,
        onFocused = { _, _ -> onFocused() },
        leftFocusRequester = mainMenuFocusRequester.takeIf { index == 0 },
        upFocusRequester = upFocusRequester,
        downFocusRequester = downFocusRequester,
        focusedScale = focusedCardScale,
    )
}
