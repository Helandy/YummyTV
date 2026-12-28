package su.afk.yummy.tv.feature.details.ui.mobile.details

import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShareText

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_explanation_episode_push

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.components.RandomAnimeFloatingButton
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.NotificationPermissionGateHost
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.rememberNotificationPermissionGate
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.onboarding.OnboardingTourEffect
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.mobileDetailsTourSteps
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.tightenVerticalSpacing
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsCollectionsSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsCommentsBar
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsDescriptionBlock
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsInfoSheet
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsLinkRow
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsLinksCard
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsMobileHero
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsMobileSkeleton
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsPickerSheets
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRatingOverviewCard
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRatingOverviewSkeleton
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsRelationsBlock
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsScreenshotsRow
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsSecondaryActions
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsUniverseSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsVideoSection
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.SubscriptionsSignInSheet
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.buildDetailsLinks
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.commentsDetailsLink
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.similarDetailsLink
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_mobile_empty
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.utils.DETAILS_ONBOARDING_TOUR_ID

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DetailsMobileScreen(
    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val details = state.details
    OnboardingTourEffect(
        tourId = DETAILS_ONBOARDING_TOUR_ID,
        steps = mobileDetailsTourSteps,
        show = state.showOnboardingTour,
        onFinished = { onEvent(DetailsState.Event.OnboardingTourFinished) },
    )
    val emptyText = stringResource(Res.string.details_mobile_empty)
    val error = state.error?.asString().takeIf { details == null }
    val listState = rememberLazyListState()
    val notificationPermissionGate = rememberNotificationPermissionGate()
    val shareText = rememberPlatformShareText()
    effect.collectAsEffect { detailsEffect ->
        when (detailsEffect) {
            is DetailsState.Effect.ShareAnime ->
                shareText(detailsEffect.url, detailsEffect.title)
        }
    }
    val isOffline = LocalIsOffline.current

    BaseScreen(
        isScroll = false,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        // Деталка открыта из кубика каталога — кубик остаётся, чтобы листать случайные тайтлы дальше.
        floatingActionButtonEnd = if (state.isRandomAnimeEnabled && details != null) {
            {
                RandomAnimeFloatingButton(
                    description = stringResource(Res.string.details_random_anime),
                    isLoading = state.isRandomAnimeLoading,
                    onClick = { onEvent(DetailsState.Event.RandomAnimeSelected) },
                )
            }
        } else {
            null
        },
        floatingActionButtonBottomPadding = 8.dp,
        customTopBar = {
            // Пока идёт первая загрузка, кнопку «назад» рисует сам скелетон на месте шапки: панель
            // Scaffold исчезала при появлении деталей раньше, чем гаснет скелетон, и постер прыгал вверх.
            if (details == null && !state.isLoading) {
                MobileTopBar(
                    title = "",
                    onBack = { onEvent(DetailsState.Event.BackSelected) },
                )
            }
        },
        isLoading = state.isLoading && details == null,
        loadingContent = { DetailsMobileSkeleton(onBack = { onEvent(DetailsState.Event.BackSelected) }) },
        error = error?.let { ErrorItem(title = it, message = it) },
        onRetry = { onEvent(DetailsState.Event.RetrySelected) },
        isEmpty = details == null,
        emptyContent = { MobileMessage(title = emptyText) },
        errorContent = error?.let { message ->
            { _, retry ->
                MobileMessage(
                    title = message,
                    actionLabel = stringResource(DesignSystemRes.string.common_retry),
                    onAction = retry,
                )
            }
        },
    ) {
        val details = requireNotNull(state.details)
        LaunchedEffect(listState, details.id) {
            snapshotFlow { listState.firstVisibleItemIndex > 0 }
                .distinctUntilChanged()
                .collect { scrolled ->
                    if (scrolled) onEvent(DetailsState.Event.CollectionsSectionVisible)
                }
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(DetailsState.Event.RefreshSelected) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxSize()
                    .testTag("details_root"),
                // Нижний отступ у ленты, а не у блока: последним может оказаться любой раздел.
                contentPadding = PaddingValues(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "hero") {
                    // Фон шапки остаётся под статус-баром, плашка лежит поверх него, а контент шапки сдвинут вниз.
                    var bannerHeightPx by remember { mutableIntStateOf(0) }
                    Box {
                        DetailsMobileHero(
                            state = state,
                            details = details,
                            onBack = { onEvent(DetailsState.Event.BackSelected) },
                            onShare = { onEvent(DetailsState.Event.ShareSelected) },
                            onNewSearch = { onEvent(DetailsState.Event.NewSearchSelected) },
                            onPosterClick = { onEvent(DetailsState.Event.PosterClicked) },
                            onInfoClick = { onEvent(DetailsState.Event.InfoSelected) },
                            onWatchSelected = { onEvent(DetailsState.Event.WatchSelected) },
                            onWatchLongClick = { onEvent(DetailsState.Event.WatchLongClicked(it)) },
                            onLibraryToggle = { onEvent(DetailsState.Event.LibraryToggled) },
                            onFavoriteToggle = { onEvent(DetailsState.Event.FavoriteToggled) },
                            topExtra = with(LocalDensity.current) { bannerHeightPx.toDp() },
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .onSizeChanged { bannerHeightPx = it.height },
                        ) {
                            OfflineBanner(isOffline = isOffline)
                        }
                    }
                }
                item(key = "actions") {
                    DetailsSecondaryActions(
                        state = state,
                        onSubscriptionsSelected = { onEvent(DetailsState.Event.SubscriptionsRouteSelected) },
                        onSubscriptionsLockedSelected = {
                            onEvent(DetailsState.Event.SubscriptionsSignInPromptSelected)
                        },
                        onEpisodesSelected = { onEvent(DetailsState.Event.EpisodesSelected) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                val hasRelations = details.studios.any { it.title.isNotBlank() } ||
                    details.creators.any { it.title.isNotBlank() } ||
                    details.genres.any { it.title.isNotBlank() }
                state.sections.forEachIndexed { index, section ->
                    when (section) {
                        DetailsSectionKind.INFO -> {
                            if (hasRelations) {
                                // Сразу под описанием студии и жанры стоят плотнее, как одна карточка с ним.
                                val followsDescription = details.description.isNotBlank() &&
                                    state.sections.getOrNull(index - 1) == DetailsSectionKind.DESCRIPTION
                                item(key = "relations") {
                                    DetailsRelationsBlock(
                                        details = details,
                                        onGenreSelected = { onEvent(DetailsState.Event.GenreSelected(it)) },
                                        onStudioSelected = { id, url ->
                                            onEvent(DetailsState.Event.StudioSelected(id, url))
                                        },
                                        onDirectorSelected = { onEvent(DetailsState.Event.DirectorSelected(it)) },
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp)
                                            .tightenVerticalSpacing(top = if (followsDescription) 14.dp else Dp.Hairline),
                                    )
                                }
                            }
                        }

                        DetailsSectionKind.DESCRIPTION -> {
                            if (details.description.isNotBlank()) {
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
                        }

                        DetailsSectionKind.SCREENSHOTS -> {
                            if (state.screenshots.isNotEmpty()) {
                                item(key = "screenshots") {
                                    DetailsScreenshotsRow(
                                        screenshots = state.screenshots,
                                        onScreenshotClick = { onEvent(DetailsState.Event.ScreenshotSelected(it)) },
                                    )
                                }
                            }
                        }

                        DetailsSectionKind.VIDEO -> {
                            val isTrailersLoading = state.isTrailersLoading && details.trailersCount > 0
                            // Пустой элемент всё равно занял бы шаг ленты и удвоил отступ между соседями.
                            if (state.trailers.isNotEmpty() || details.trailersCount > 0 || details.bloggerVideosCount > 0) {
                                item(key = "video") {
                                    if (details.trailersCount > 0) {
                                        LaunchedEffect(details.id) {
                                            onEvent(DetailsState.Event.TrailersSectionVisible)
                                        }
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
                        }

                        DetailsSectionKind.RATING -> {
                            val ratingOverview = state.ratingOverview
                            if (ratingOverview != null) {
                                item(key = "rating") {
                                    LaunchedEffect(details.id) {
                                        onEvent(DetailsState.Event.RatingSectionVisible)
                                    }
                                    DetailsRatingOverviewCard(
                                        overview = ratingOverview,
                                        userRating = state.userRating,
                                        onClick = { onEvent(DetailsState.Event.RatingScreenSelected) },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            } else if (!state.isRatingOverviewLoaded || state.isRatingOverviewLoading) {
                                item(key = "rating") {
                                    LaunchedEffect(details.id) {
                                        onEvent(DetailsState.Event.RatingSectionVisible)
                                    }
                                    DetailsRatingOverviewSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }

                        DetailsSectionKind.UNIVERSE -> {
                            state.details?.takeIf { it.viewingOrder.size > 1 }?.let { details ->
                                item(key = "universe") {
                                    DetailsUniverseSection(
                                        items = details.viewingOrder,
                                        currentAnimeId = details.id,
                                        onAnimeClick = { onEvent(DetailsState.Event.AnimeSelected(it)) },
                                        onShowAllClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                                    )
                                }
                            }
                        }

                        DetailsSectionKind.SIMILAR -> {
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

                        DetailsSectionKind.COLLECTIONS -> {
                            if (state.collections.isNotEmpty()) {
                                item(key = "collections") {
                                    DetailsCollectionsSection(
                                        collections = state.collections,
                                        onCollectionClick = { onEvent(DetailsState.Event.CollectionSelected(it)) },
                                        onShowAllClick = { onEvent(DetailsState.Event.CollectionsSelected) },
                                    )
                                }
                            }
                        }

                        DetailsSectionKind.REVIEWS -> {
                            if (details.reviewsCount > 0) {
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
                        }

                        DetailsSectionKind.COMMENTS -> {
                            item(key = "comments") {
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
                state.error?.let { error ->
                    item(key = "soft_error") {
                        MobileMessage(
                            title = error.asString(),
                            actionLabel = stringResource(DesignSystemRes.string.common_retry),
                            onAction = { onEvent(DetailsState.Event.RetrySelected) },
                        )
                    }
                }
            }
        }
        DetailsPickerSheets(
            state = state,
            onLibraryListSelected = { list ->
                val select = DetailsState.Event.LibraryListSelected(list)
                // О новых сериях «Смотрю» сообщают пуши — разрешение предлагаем один раз.
                if (state.isSignedIn && list == UserAnimeList.WATCHING && state.episodePushPromptAvailable) {
                    onEvent(DetailsState.Event.EpisodePushPromptShown)
                    notificationPermissionGate { onEvent(select) }
                } else {
                    onEvent(select)
                }
            },
            onLibraryDismiss = { onEvent(DetailsState.Event.LibraryListPickerDismissed) },
            onSubscriptionToggle = { onEvent(DetailsState.Event.SubscriptionToggled(it)) },
            onSubscriptionsDismiss = { onEvent(DetailsState.Event.SubscriptionsDismissed) },
            onBalancerConfirmed = { onEvent(DetailsState.Event.BalancerConfirmed(it)) },
            onBalancerDismiss = { onEvent(DetailsState.Event.BalancerPickerDismissed) },
            onDubbingSelected = { onEvent(DetailsState.Event.DubbingSelected(it.video)) },
            onDubbingDismiss = { onEvent(DetailsState.Event.DubbingPickerDismissed) },
            onBalancerStarClick = { onEvent(DetailsState.Event.BalancerStarToggled(it)) },
            onDubbingStarClick = { onEvent(DetailsState.Event.DubbingStarToggled(it.item.name)) },
        )
        NotificationPermissionGateHost(
            state = notificationPermissionGate,
            permissionWasRequested = state.notificationPermissionRequested,
            onPermissionRequested = { onEvent(DetailsState.Event.NotificationPermissionRequested) },
            explanation = stringResource(DesignSystemRes.string.notification_permission_explanation_episode_push),
        )
        if (state.showInfoSheet) {
            state.details?.let { details ->
                DetailsInfoSheet(
                    titles = (listOf(details.title) + details.otherTitles)
                        .filter { it.isNotBlank() }
                        .distinct(),
                    onDismiss = { onEvent(DetailsState.Event.InfoDismissed) },
                )
            }
        }
        if (state.showSubscriptionsSignInPrompt) {
            SubscriptionsSignInSheet(
                onSignIn = { onEvent(DetailsState.Event.SignInSelected) },
                onDismiss = { onEvent(DetailsState.Event.SubscriptionsSignInPromptDismissed) },
            )
        }
    }
}
