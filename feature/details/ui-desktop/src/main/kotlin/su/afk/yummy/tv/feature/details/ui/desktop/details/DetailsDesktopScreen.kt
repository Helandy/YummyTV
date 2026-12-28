package su.afk.yummy.tv.feature.details.ui.desktop.details

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopBlurredBackdrop
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCircleIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.action_copied
import su.afk.yummy.tv.core.designsystem.desktop.action_copy_link
import su.afk.yummy.tv.core.designsystem.desktop.action_hints
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view.DesktopScreenshot
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsCollectionsRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsCommentsRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsHeroBanner
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsLinkRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsRatingOverviewSection
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsUniverseRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsVideoSection

@Composable
fun DetailsDesktopScreen(
    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val details = state.details
    val displayTitle = details?.title.orEmpty()
    val displayPoster = details?.poster?.big ?: details?.poster?.medium ?: details?.poster?.small
    val backdropUrl = state.screenshots.firstOrNull { !it.url.isNullOrBlank() }?.url ?: displayPoster
    val showHeroChips = !state.minimalDetails && DetailsSectionKind.INFO in state.sections
    val showHeroDescription = !state.minimalDetails && DetailsSectionKind.DESCRIPTION in state.sections
    val feedSections = state.sections.filter { section ->
        when (section) {
            DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION -> false
            DetailsSectionKind.SCREENSHOTS -> !state.minimalDetails && state.screenshots.any { !it.url.isNullOrBlank() }
            else -> true
        }
    }

    var notice by remember(details?.id) { mutableStateOf<StringResource?>(null) }
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is DetailsState.Effect.ShareAnime -> {
                    notice = runCatching {
                        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(action.url), null)
                        Res.string.action_copied
                    }.getOrDefault(Res.string.desktop_error)
                }
            }
        }
    }

    LaunchedEffect(listState, details?.id) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 }
            .distinctUntilChanged()
            .collect { scrolled ->
                if (scrolled) onEvent(DetailsState.Event.CollectionsSectionVisible)
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed размытый фон постера на весь экран (как в TV `DetailsBody`)
        DesktopBlurredBackdrop(imageUrl = backdropUrl)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .testTag("detailsList")
                .fillMaxSize()
                .padding(end = 10.dp),
            contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 64.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            if (state.error != null) {
                item(key = "error") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    ) {
                        Text(
                            text = stringResource(Res.string.desktop_error),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (state.showSectionsHint) {
                item(key = "hint") {
                    DesktopTonalPill(
                        text = stringResource(Res.string.action_hints) + " ×",
                        onClick = { onEvent(DetailsState.Event.SectionsHintDismissed) },
                        height = 34.dp,
                        modifier = Modifier.testTag("hideSectionHint"),
                    )
                }
            }

            item(key = "hero") {
                DetailsHeroBanner(
                    details = details,
                    state = state,
                    displayTitle = displayTitle,
                    displayPoster = displayPoster,
                    showChips = showHeroChips,
                    showDescription = showHeroDescription,
                    onEvent = onEvent,
                )
            }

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

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        )

        // Минималистичные полупрозрачные плавающие кнопки навигации поверх размытого фона
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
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
                    enabled = details != null,
                    onClick = { onEvent(DetailsState.Event.ShareSelected) },
                    containerColor = Color.Black.copy(alpha = 0.42f),
                    size = 38.dp,
                    modifier = Modifier.testTag("copyTitleLink"),
                )
                if (!state.isSignedIn) {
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

        if (state.isLoading || state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
