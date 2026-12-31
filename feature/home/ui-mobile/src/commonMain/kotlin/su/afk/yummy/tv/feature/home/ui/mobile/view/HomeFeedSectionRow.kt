package su.afk.yummy.tv.feature.home.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.components.lazy.KeepLazyListAtStartOnNewHead
import su.afk.yummy.tv.core.designsystem.dimensions.MobilePosterGridHorizontalPadding
import su.afk.yummy.tv.core.designsystem.dimensions.currentMobilePosterCellWidth
import su.afk.yummy.tv.core.designsystem.dimensions.currentMobilePosterSpacing
import su.afk.yummy.tv.core.designsystem.locals.LocalPosterCardSize
import su.afk.yummy.tv.core.designsystem.mobile.MobileSectionHeader
import su.afk.yummy.tv.core.designsystem.mobile.cards.COLLECTION_ROW_COLLAGE_ASPECT_RATIO
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileCollectionCard
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSection
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.resources.home_section_my_new_episodes
import su.afk.yummy.tv.feature.home.ui.mobile.utils.newEpisodeBadge
import su.afk.yummy.tv.feature.home.ui.mobile.utils.newEpisodeSubtitle
import su.afk.yummy.tv.feature.home.ui.mobile.utils.showMobileCardMetadata
import su.afk.yummy.tv.feature.home.resources.Res as HomeRes

private val HOME_CARD_REFERENCE_WIDTH = 412.dp

@Composable
internal fun HomeFeedSectionRow(
    section: HomeFeedSection,
    onItemSelected: (HomeFeedItem) -> Unit,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onItemLongClick: ((HomeFeedItem) -> Unit)? = null,
) {
    val showCardMetadata = section.type.showMobileCardMetadata()
    val listState = rememberLazyListState()
    KeepLazyListAtStartOnNewHead(state = listState, headKey = section.items.firstOrNull()?.id)

    // Главная не зависит от настройки размера карточек: ряды всегда считаются по стандартному размеру.
    CompositionLocalProvider(LocalPosterCardSize provides PosterCardSize.STANDARD) {
        BoxWithConstraints {
            // Ширину считаем от портретной ширины телефона: на повороте/fold карточки не уменьшаются,
            // в ряду просто помещается больше карточек.
            val cardWidth = currentMobilePosterCellWidth(minOf(maxWidth, HOME_CARD_REFERENCE_WIDTH))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MobileSectionHeader(
                    title = if (section.type ==
                        HomeFeedSectionType.MY_NEW_EPISODES
                    ) {
                        stringResource(HomeRes.string.home_section_my_new_episodes)
                    } else {
                        section.title
                    },
                    modifier = Modifier.padding(horizontal = MobilePosterGridHorizontalPadding),
                    trailingActionLabel = actionLabel,
                    onTrailingActionClick = onActionClick,
                )
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = MobilePosterGridHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(currentMobilePosterSpacing()),
                ) {
                    items(section.items, key = { lazyKey("homeitem", it.id) }) { item ->
                        Box(modifier = Modifier.testTag("anime_card")) {
                            val collection = item.collection
                            if (collection != null) {
                                MobileCollectionCard(
                                    title = item.title,
                                    posterUrls = collection.posterUrls,
                                    onClick = { onItemSelected(item) },
                                    badge = {
                                        CollectionStatBadges(
                                            likes = collection.likes,
                                            views = collection.views,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp),
                                        )
                                    },
                                    modifier = Modifier.width(cardWidth * 2),
                                    collageAspectRatio = COLLECTION_ROW_COLLAGE_ASPECT_RATIO,
                                )
                            } else {
                                HomeItemCard(
                                    item = item,
                                    showMetadata = showCardMetadata,
                                    subtitle = item.newEpisodeSubtitle(),
                                    badge = item.newEpisodeBadge(),
                                    showYear = section.type == HomeFeedSectionType.RECOMMENDATIONS,
                                    cardWidth = cardWidth,
                                    onClick = { onItemSelected(item) },
                                    onLongClick = onItemLongClick?.let { { it(item) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
