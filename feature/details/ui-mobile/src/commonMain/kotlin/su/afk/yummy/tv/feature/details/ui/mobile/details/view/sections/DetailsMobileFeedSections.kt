package su.afk.yummy.tv.feature.details.ui.mobile.details.view.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.tightenVerticalSpacing
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsCollectionsSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsCommentsBar
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsDescriptionBlock
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsLinkRow
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsLinksCard
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRatingOverviewCard
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRatingOverviewSkeleton
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRelationsBlock
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsScreenshotsRow
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsUniverseSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsVideoSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.buildDetailsLinks
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.commentsDetailsLink
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.similarDetailsLink

internal fun LazyListScope.detailsMobileFeedSections(
    state: DetailsState.State,
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val hasRelations = details.studios.any { it.title.isNotBlank() } ||
        details.creators.any { it.title.isNotBlank() } ||
        details.genres.any { it.title.isNotBlank() }

    state.sections.forEachIndexed { index, section ->
        when (section) {
            DetailsSectionKind.INFO -> mobileRelationsItem(state, details, index, hasRelations, onEvent)
            DetailsSectionKind.DESCRIPTION -> mobileDescriptionItem(state, details, index, hasRelations)
            DetailsSectionKind.SCREENSHOTS -> mobileScreenshotsItem(state, onEvent)
            DetailsSectionKind.VIDEO -> mobileVideoItem(state, details, onEvent)
            DetailsSectionKind.RATING -> mobileRatingItem(state, details, onEvent)
            DetailsSectionKind.UNIVERSE -> mobileUniverseItem(details, onEvent)
            DetailsSectionKind.SIMILAR -> mobileSimilarItem(state, details, index, onEvent)
            DetailsSectionKind.COLLECTIONS -> mobileCollectionsItem(state, onEvent)
            DetailsSectionKind.REVIEWS -> mobileReviewsItem(details, onEvent)
            DetailsSectionKind.COMMENTS -> item(key = "comments") {
                DetailsCommentsBar(
                    commentsDetailsLink(
                        commentsBadge = details.commentsCount.takeIf { it > 0 }?.toCompactCount(),
                        onCommentsSelected = { onEvent(DetailsState.Event.CommentsSelected) },
                    ),
                )
            }
        }
    }
}

private fun LazyListScope.mobileRelationsItem(
    state: DetailsState.State,
    details: AnimeDetails,
    index: Int,
    hasRelations: Boolean,
    onEvent: (DetailsState.Event) -> Unit,
) {
    if (!hasRelations) return
    // Сразу под описанием студии и жанры стоят плотнее, как одна карточка с ним.
    val followsDescription = details.description.isNotBlank() &&
        state.sections.getOrNull(index - 1) == DetailsSectionKind.DESCRIPTION
    item(key = "relations") {
        DetailsRelationsBlock(
            details = details,
            onGenreSelected = { onEvent(DetailsState.Event.GenreSelected(it)) },
            onStudioSelected = { id, url -> onEvent(DetailsState.Event.StudioSelected(id, url)) },
            onDirectorSelected = { onEvent(DetailsState.Event.DirectorSelected(it)) },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .tightenVerticalSpacing(top = if (followsDescription) 14.dp else Dp.Hairline),
        )
    }
}

private fun LazyListScope.mobileDescriptionItem(
    state: DetailsState.State,
    details: AnimeDetails,
    index: Int,
    hasRelations: Boolean,
) {
    if (details.description.isBlank()) return
    // Сразу под студиями и жанрами описание стоит плотнее, как одна карточка с ними.
    val followsRelations = hasRelations &&
        state.sections.getOrNull(index - 1) == DetailsSectionKind.INFO
    item(key = "description") {
        DetailsDescriptionBlock(
            description = details.description,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .tightenVerticalSpacing(top = if (followsRelations) 14.dp else Dp.Hairline),
        )
    }
}

private fun LazyListScope.mobileScreenshotsItem(
    state: DetailsState.State,
    onEvent: (DetailsState.Event) -> Unit,
) {
    if (state.screenshots.isEmpty()) return
    item(key = "screenshots") {
        DetailsScreenshotsRow(
            screenshots = state.screenshots,
            onScreenshotClick = { onEvent(DetailsState.Event.ScreenshotSelected(it)) },
        )
    }
}

private fun LazyListScope.mobileVideoItem(
    state: DetailsState.State,
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val isTrailersLoading = state.isTrailersLoading && details.trailersCount > 0
    // Пустой элемент всё равно занял бы шаг ленты и удвоил отступ между соседями.
    if (state.trailers.isEmpty() && details.trailersCount <= 0 && details.bloggerVideosCount <= 0) return
    item(key = "video") {
        if (details.trailersCount > 0) {
            LaunchedEffect(details.id) { onEvent(DetailsState.Event.TrailersSectionVisible) }
        }
        DetailsVideoSection(
            trailers = state.trailers,
            bloggerVideosImageModels = details.poster.posterUrls(),
            isTrailersLoading = isTrailersLoading,
            hasBloggerVideos = details.bloggerVideosCount > 0,
            onTrailersClick = { onEvent(DetailsState.Event.TrailersSelected) },
            onBloggerVideosClick = { onEvent(DetailsState.Event.BloggerVideosSelected) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

private fun LazyListScope.mobileRatingItem(
    state: DetailsState.State,
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val ratingOverview = state.ratingOverview
    if (ratingOverview != null) {
        item(key = "rating") {
            LaunchedEffect(details.id) { onEvent(DetailsState.Event.RatingSectionVisible) }
            DetailsRatingOverviewCard(
                overview = ratingOverview,
                userRating = state.userRating,
                onClick = { onEvent(DetailsState.Event.RatingScreenSelected) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    } else if (!state.isRatingOverviewLoaded || state.isRatingOverviewLoading) {
        item(key = "rating") {
            LaunchedEffect(details.id) { onEvent(DetailsState.Event.RatingSectionVisible) }
            DetailsRatingOverviewSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

private fun LazyListScope.mobileUniverseItem(
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    if (details.viewingOrder.size <= 1) return
    item(key = "universe") {
        DetailsUniverseSection(
            items = details.viewingOrder,
            currentAnimeId = details.id,
            onAnimeClick = { onEvent(DetailsState.Event.AnimeSelected(it)) },
            onShowAllClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
        )
    }
}

private fun LazyListScope.mobileSimilarItem(
    state: DetailsState.State,
    details: AnimeDetails,
    index: Int,
    onEvent: (DetailsState.Event) -> Unit,
) {
    // Ближе к «Вселенной» выше и к коллекциям ниже, чем общий шаг ленты.
    val previous = state.sections.getOrNull(index - 1)
    val next = state.sections.getOrNull(index + 1)
    item(key = "similar") {
        DetailsLinkRow(
            link = similarDetailsLink { onEvent(DetailsState.Event.SimilarSelected) },
            modifier = Modifier.tightenVerticalSpacing(
                top = if (previous == DetailsSectionKind.UNIVERSE && details.viewingOrder.size > 1) {
                    12.dp
                } else {
                    Dp.Hairline
                },
                bottom = if (next == DetailsSectionKind.COLLECTIONS && state.collections.isNotEmpty()) {
                    8.dp
                } else {
                    Dp.Hairline
                },
            ),
        )
    }
}

private fun LazyListScope.mobileCollectionsItem(
    state: DetailsState.State,
    onEvent: (DetailsState.Event) -> Unit,
) {
    if (state.collections.isEmpty()) return
    item(key = "collections") {
        DetailsCollectionsSection(
            collections = state.collections,
            onCollectionClick = { onEvent(DetailsState.Event.CollectionSelected(it)) },
            onShowAllClick = { onEvent(DetailsState.Event.CollectionsSelected) },
        )
    }
}

private fun LazyListScope.mobileReviewsItem(
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    if (details.reviewsCount <= 0) return
    item(key = "links") {
        DetailsLinksCard(
            links = buildDetailsLinks(
                reviewsCount = details.reviewsCount,
                reviewsBadge = details.reviewsCount.toCompactCount(),
                onReviewsSelected = { onEvent(DetailsState.Event.ReviewsSelected) },
            ),
        )
    }
}
