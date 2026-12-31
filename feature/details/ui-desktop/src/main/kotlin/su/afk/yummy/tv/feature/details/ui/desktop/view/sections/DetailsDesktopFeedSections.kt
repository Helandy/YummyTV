package su.afk.yummy.tv.feature.details.ui.desktop.view.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCircleIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.action_copy_link
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view.DesktopScreenshot
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsCollectionsRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsCommentsRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsLinkRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsRatingOverviewSection
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsUniverseRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsVideoSection
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

internal fun LazyListScope.detailsDesktopFeedSections(
    feedSections: List<DetailsSectionKind>,
    state: DetailsState.State,
    details: AnimeDetails?,
    displayPoster: String?,
    onEvent: (DetailsState.Event) -> Unit,
) {
    feedSections.forEach { section ->
        when (section) {
            DetailsSectionKind.SCREENSHOTS -> item(key = "screenshots") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DesktopSectionHeader(
                        title = stringResource(Res.string.details_screenshots),
                        action = {
                            TextButton(
                                onClick = { onEvent(DetailsState.Event.ScreenshotsSelected) },
                                modifier = Modifier.testTag("openScreenshots"),
                            ) {
                                Text(
                                    text = stringResource(Res.string.details_screenshots),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                    DesktopHorizontalCarousel {
                        itemsIndexed(state.screenshots) { index, screenshot ->
                            if (!screenshot.url.isNullOrBlank()) {
                                DesktopScreenshot(
                                    screenshot = screenshot,
                                    contentDescription = stringResource(Res.string.details_screenshots),
                                    modifier = Modifier
                                        .width(268.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { onEvent(DetailsState.Event.ScreenshotSelected(index)) },
                                )
                            }
                        }
                    }
                }
            }

            DetailsSectionKind.VIDEO -> item(key = "video") {
                if ((details?.trailersCount ?: 0) > 0) {
                    LaunchedEffect(details?.id) {
                        onEvent(DetailsState.Event.TrailersSectionVisible)
                    }
                }
                DetailsVideoSection(
                    trailers = state.trailers,
                    posterUrl = displayPoster,
                    hasBloggerVideos = (details?.bloggerVideosCount ?: 0) > 0,
                    onEvent = onEvent,
                )
            }

            DetailsSectionKind.RATING -> item(key = "rating") {
                LaunchedEffect(details?.id) {
                    onEvent(DetailsState.Event.RatingSectionVisible)
                }
                DetailsRatingOverviewSection(
                    overview = state.ratingOverview,
                    userRating = state.userRating,
                    onClick = { onEvent(DetailsState.Event.RatingScreenSelected) },
                )
            }

            DetailsSectionKind.UNIVERSE -> {
                val viewingOrder = details?.viewingOrder.orEmpty()
                if (viewingOrder.size > 1 && details != null) {
                    item(key = "universe") {
                        DetailsUniverseRow(
                            items = viewingOrder,
                            currentAnimeId = details.id,
                            onAnimeClick = { onEvent(DetailsState.Event.AnimeSelected(it)) },
                            onShowAllClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                        )
                    }
                }
            }

            DetailsSectionKind.SIMILAR -> item(key = "similar") {
                DetailsLinkRow(
                    label = stringResource(Res.string.desktop_similar_title),
                    icon = DesktopIcons.CatalogGrid,
                    onClick = { onEvent(DetailsState.Event.SimilarSelected) },
                    modifier = Modifier.testTag("title_similar"),
                )
            }

            DetailsSectionKind.COLLECTIONS -> item(key = "collections") {
                DetailsCollectionsRow(
                    collections = state.collections,
                    badge = state.collectionsBadge,
                    onCollectionClick = { onEvent(DetailsState.Event.CollectionSelected(it)) },
                    onShowAllClick = { onEvent(DetailsState.Event.CollectionsSelected) },
                )
            }

            DetailsSectionKind.REVIEWS -> item(key = "reviews") {
                DetailsLinkRow(
                    label = stringResource(Res.string.community_reviews),
                    icon = DesktopIcons.Star,
                    badge = details?.reviewsCount?.takeIf { it > 0 }?.toCompactCount(),
                    onClick = { onEvent(DetailsState.Event.ReviewsSelected) },
                    modifier = Modifier.testTag("title_reviews"),
                )
            }

            DetailsSectionKind.COMMENTS -> item(key = "comments") {
                DetailsCommentsRow(
                    commentsBadge = details?.commentsCount?.takeIf { it > 0 }?.toCompactCount(),
                    onCommentsClick = { onEvent(DetailsState.Event.CommentsSelected) },
                    onSearchClick = { onEvent(DetailsState.Event.NewSearchSelected) },
                )
            }

            else -> Unit
        }
    }
}

@Composable
internal fun DetailsDesktopFloatingBar(
    hasDetails: Boolean,
    isSignedIn: Boolean,
    notice: StringResource?,
    onEvent: (DetailsState.Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        DesktopCircleIconButton(
            icon = DesktopIcons.Back,
            contentDescription = stringResource(Res.string.desktop_back),
            onClick = { onEvent(DetailsState.Event.BackSelected) },
            containerColor = Color.Black.copy(alpha = 0.42f),
            size = 38.dp,
            modifier = Modifier.testTag("back"),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            notice?.let { msg ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                ) {
                    Text(
                        text = stringResource(msg),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            DesktopCircleIconButton(
                icon = DesktopIcons.Refresh,
                contentDescription = stringResource(Res.string.community_refresh),
                onClick = { onEvent(DetailsState.Event.RefreshSelected) },
                containerColor = Color.Black.copy(alpha = 0.42f),
                size = 38.dp,
                modifier = Modifier.testTag("detailsRefresh"),
            )
            DesktopCircleIconButton(
                icon = DesktopIcons.Dice,
                contentDescription = stringResource(DetailsRes.string.details_random_anime),
                onClick = { onEvent(DetailsState.Event.RandomAnimeSelected) },
                containerColor = Color.Black.copy(alpha = 0.42f),
                size = 38.dp,
                modifier = Modifier.testTag("detailsRandom"),
            )
            DesktopCircleIconButton(
                icon = DesktopIcons.Copy,
                contentDescription = stringResource(Res.string.action_copy_link),
                enabled = hasDetails,
                onClick = { onEvent(DetailsState.Event.ShareSelected) },
                containerColor = Color.Black.copy(alpha = 0.42f),
                size = 38.dp,
                modifier = Modifier.testTag("copyTitleLink"),
            )
            if (!isSignedIn) {
                DesktopTonalPill(
                    text = stringResource(Res.string.account_sign_in),
                    icon = DesktopIcons.Account,
                    onClick = { onEvent(DetailsState.Event.SignInSelected) },
                    containerColor = Color.Black.copy(alpha = 0.42f),
                    height = 38.dp,
                    modifier = Modifier.testTag("detailsLogin"),
                )
            }
        }
    }
}
