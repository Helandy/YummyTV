package su.afk.yummy.tv.feature.details.ui.mobile.details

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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.components.RandomAnimeFloatingButton
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.onboarding.OnboardingTourEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShareText
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_empty
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.mobileDetailsTourSteps
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsMobileHero
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsMobileSkeleton
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsSecondaryActions
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.sections.DetailsMobileOverlaysHost
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.sections.detailsMobileFeedSections
import su.afk.yummy.tv.feature.details.utils.DETAILS_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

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
        // Пока идёт первая загрузка, кнопку «назад» рисует сам скелетон на месте шапки: панель
        // Scaffold исчезала при появлении деталей раньше, чем гаснет скелетон, и постер прыгал вверх.
        customTopBar = {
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
        val loadedDetails = requireNotNull(state.details)
        LaunchedEffect(listState, loadedDetails.id) {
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
                            details = loadedDetails,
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
                detailsMobileFeedSections(
                    state = state,
                    details = loadedDetails,
                    onEvent = onEvent,
                )
                state.error?.let { softError ->
                    item(key = "soft_error") {
                        MobileMessage(
                            title = softError.asString(),
                            actionLabel = stringResource(DesignSystemRes.string.common_retry),
                            onAction = { onEvent(DetailsState.Event.RetrySelected) },
                        )
                    }
                }
            }
        }
        DetailsMobileOverlaysHost(
            state = state,
            onEvent = onEvent,
        )
    }
}
