package su.afk.yummy.tv.feature.details.ui.tv.details.view.body

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_recommended_title
import su.afk.yummy.tv.feature.details.resources.details_reviews
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.focusKey
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsCollectionsRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsCommentsRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsLinkRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsRatingOverviewSection
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsScreenshotsRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsUniverseRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsVideoSection

internal fun resolveHiddenDetailsActions(hasScreenshots: Boolean): Set<DetailsButtonAction> = buildSet {
    // Содержимое «Детали» целиком есть в хиро и в блоке описания.
    add(DetailsButtonAction.FULL_DETAILS)
    if (hasScreenshots) add(DetailsButtonAction.SCREENSHOTS)
    // Вселенная и коллекции есть в ленте, когда есть что показывать; пустые экраны по кнопке не нужны.
    add(DetailsButtonAction.VIEWING_ORDER)
    add(DetailsButtonAction.TRAILERS)
    add(DetailsButtonAction.RATING)
    add(DetailsButtonAction.COLLECTIONS)
    add(DetailsButtonAction.BLOGGER_VIDEOS)
    // Похожее и комментарии есть в ленте всегда; без рецензий кнопка вела бы на пустой экран.
    add(DetailsButtonAction.SIMILAR)
    add(DetailsButtonAction.COMMENTS)
    add(DetailsButtonAction.REVIEWS)
}

internal fun hasHeroChipsData(
    showHeroChips: Boolean,
    details: AnimeDetails,
): Boolean = showHeroChips && (
    details.genres.any { it.id != null && it.title.isNotBlank() } ||
        details.studios.any { it.id != null && it.title.isNotBlank() } ||
        details.creators.any { it.id != null && it.title.isNotBlank() }
    )

internal fun resolveVisibleDetailsFeedSections(
    sections: List<DetailsSectionKind>,
    details: AnimeDetails,
    state: DetailsState.State,
    hasScreenshots: Boolean,
    hasBloggerVideos: Boolean,
    hasUniverse: Boolean,
): List<DetailsSectionKind> = sections.filter { section ->
    when (section) {
        // Показываются внутри хиро.
        DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION -> false
        DetailsSectionKind.SCREENSHOTS -> hasScreenshots
        DetailsSectionKind.VIDEO -> details.trailersCount > 0 || state.trailers.isNotEmpty() || hasBloggerVideos
        DetailsSectionKind.RATING -> true
        DetailsSectionKind.UNIVERSE -> hasUniverse
        DetailsSectionKind.SIMILAR -> true
        DetailsSectionKind.COLLECTIONS -> state.collections.isNotEmpty()
        DetailsSectionKind.REVIEWS -> details.reviewsCount > 0
        DetailsSectionKind.COMMENTS -> true
    }
}

internal fun LazyListScope.detailsFeedSections(
    feedSections: List<DetailsSectionKind>,
    state: DetailsState.State,
    details: AnimeDetails,
    userRating: Int?,
    hasBloggerVideos: Boolean,
    neighborsModifier: (Int) -> Modifier,
    sectionFocusModifier: @Composable (Modifier, String) -> Modifier,
    rowItemFocus: (String) -> @Composable (Int) -> Modifier,
    onEvent: (DetailsState.Event) -> Unit,
    onTrailersSelected: () -> Unit,
    onBloggerVideosSelected: () -> Unit,
    onRatingScreenSelected: () -> Unit,
    onViewingOrderSelected: () -> Unit,
    onSimilarSelected: () -> Unit,
    onCollectionsSelected: () -> Unit,
    onReviewsSelected: () -> Unit,
    onCommentsSelected: () -> Unit,
) {
    feedSections.forEachIndexed { position, section ->
        val neighbors = neighborsModifier(position)
        when (section) {
            DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION -> Unit
            DetailsSectionKind.SCREENSHOTS -> item(key = "screenshots", contentType = "screenshots") {
                DetailsScreenshotsRow(
                    screenshots = state.screenshots,
                    onScreenshotClick = { onEvent(DetailsState.Event.ScreenshotSelected(it)) },
                    modifier = neighbors.tvWholeItemBringIntoView(),
                    itemFocusModifier = rowItemFocus(section.focusKey),
                )
            }

            DetailsSectionKind.VIDEO -> item(key = "video", contentType = "video") {
                if (details.trailersCount > 0) {
                    LaunchedEffect(details.id) {
                        onEvent(DetailsState.Event.TrailersSectionVisible)
                    }
                }
                DetailsVideoSection(
                    trailers = state.trailers,
                    bloggerVideosImageModels = details.poster.posterUrls(),
                    hasBloggerVideos = hasBloggerVideos,
                    onTrailersClick = onTrailersSelected,
                    onBloggerVideosClick = onBloggerVideosSelected,
                    modifier = neighbors.tvWholeItemBringIntoView(),
                    itemFocusModifier = rowItemFocus(section.focusKey),
                )
            }

            DetailsSectionKind.RATING -> item(key = "rating", contentType = "rating") {
                LaunchedEffect(details.id) {
                    onEvent(DetailsState.Event.RatingSectionVisible)
                }
                DetailsRatingOverviewSection(
                    overview = state.ratingOverview,
                    userRating = userRating,
                    onClick = onRatingScreenSelected,
                    modifier = sectionFocusModifier(neighbors, section.focusKey).tvWholeItemBringIntoView(),
                )
            }

            DetailsSectionKind.UNIVERSE -> item(key = "universe", contentType = "universe") {
                DetailsUniverseRow(
                    items = details.viewingOrder,
                    currentAnimeId = details.id,
                    onAnimeClick = { onEvent(DetailsState.Event.AnimeSelected(it)) },
                    onShowAllClick = onViewingOrderSelected,
                    modifier = neighbors.tvWholeItemBringIntoView(),
                    itemFocusModifier = rowItemFocus(section.focusKey),
                )
            }

            DetailsSectionKind.SIMILAR -> item(key = "similar", contentType = "link_row") {
                DetailsLinkRow(
                    label = stringResource(Res.string.details_mobile_recommended_title),
                    icon = Icons.Filled.AutoAwesome,
                    onClick = onSimilarSelected,
                    modifier = sectionFocusModifier(neighbors, section.focusKey).tvWholeItemBringIntoView(),
                )
            }

            DetailsSectionKind.COLLECTIONS -> item(key = "collections", contentType = "collections") {
                DetailsCollectionsRow(
                    collections = state.collections,
                    onCollectionClick = { onEvent(DetailsState.Event.CollectionSelected(it)) },
                    onShowAllClick = onCollectionsSelected,
                    modifier = neighbors.tvWholeItemBringIntoView(),
                    itemFocusModifier = rowItemFocus(section.focusKey),
                )
            }

            DetailsSectionKind.REVIEWS -> item(key = "reviews", contentType = "link_row") {
                DetailsLinkRow(
                    label = stringResource(Res.string.details_reviews),
                    icon = Icons.Filled.RateReview,
                    badge = details.reviewsCount.toCompactCount(),
                    onClick = onReviewsSelected,
                    modifier = sectionFocusModifier(neighbors, section.focusKey).tvWholeItemBringIntoView(),
                )
            }

            DetailsSectionKind.COMMENTS -> item(key = "comments", contentType = "comments") {
                DetailsCommentsRow(
                    commentsBadge = details.commentsCount.takeIf { it > 0 }?.toCompactCount(),
                    onCommentsClick = onCommentsSelected,
                    onSearchClick = { onEvent(DetailsState.Event.NewSearchSelected) },
                    modifier = sectionFocusModifier(neighbors, section.focusKey).tvWholeItemBringIntoView(),
                )
            }
        }
    }
}
