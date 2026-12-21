package su.afk.yummy.tv.feature.home.ui.mobile

import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.InfoBanner
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.MobileSectionHeader
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.scroll.PinToEndOnViewportChange
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.feature.home.ui.mobile.view.ContinueWatchingSection
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeAnnouncementDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeBoostyPromptDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeCommunityPromptDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeContinueWatchingActionsSheet
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeFeedSectionRow
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeHeroCarousel
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeMobileSearchBar
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeMobileSkeleton
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeQuickActionsSection
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeRecommendationActionsSheet
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeSupportPromptDialog
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_error_status_hint
import su.afk.yummy.tv.feature.home.resources.home_error_status_url
import su.afk.yummy.tv.feature.home.resources.home_load_error
import su.afk.yummy.tv.feature.home.resources.home_mobile_all
import su.afk.yummy.tv.feature.home.resources.home_mobile_more
import su.afk.yummy.tv.feature.home.resources.home_mobile_recommendation_undo
import su.afk.yummy.tv.feature.home.resources.home_mobile_reviews
import su.afk.yummy.tv.feature.home.resources.home_mobile_schedule
import su.afk.yummy.tv.feature.home.resources.home_season_title
import su.afk.yummy.tv.feature.home.utils.hasInitialContent
import su.afk.yummy.tv.feature.home.utils.isFirstScreenSettled
import su.afk.yummy.tv.feature.home.utils.toSectionType
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        HomeMobileScreen(
            HomeState.State(isLoading = false, isContinueWatchingLoaded = true),
            emptyFlow(),
        ) {}
    }

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun HomeMobileScreenLoadingPreview() = ScreenPreviewTheme {
    HomeMobileScreen(HomeState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun HomeMobileScreenErrorPreview() = ScreenPreviewTheme {
    HomeMobileScreen(
        HomeState.State(
            isLoading = false,
            isContinueWatchingLoaded = true,
            error = UiText.ComposeRes(Res.string.home_load_error),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeMobileScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val undoLabel = stringResource(Res.string.home_mobile_recommendation_undo)
    var recommendationActionItem by remember { mutableStateOf<HomeFeedItem?>(null) }
    var continueWatchingActionEntry by remember { mutableStateOf<HomeContinueWatchingItem?>(null) }

    LaunchedEffect(Unit) {
        onEvent(HomeState.Event.ScreenResumed)
    }

    effect.collectAsEffect { event ->
        when (event) {
            is HomeState.Effect.ShowToast -> {
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
            }

            is HomeState.Effect.OpenUri -> context.openExternalUri(event.uri)

            is HomeState.Effect.ShowRecommendationUndo -> {
                snackbarScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message.effectText(),
                        actionLabel = undoLabel,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onEvent(HomeState.Event.RecommendationRestoreRequested(event.animeId))
                    }
                }
            }

            is HomeState.Effect.ShowContinueWatchingUndo -> {
                snackbarScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message.effectText(),
                        actionLabel = undoLabel,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onEvent(HomeState.Event.ContinueWatchingRemoveUndone(event.animeId))
                    }
                }
            }
        }
    }

    val currentOnEvent = rememberUpdatedState(onEvent)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnEvent.value(HomeState.Event.ScreenResumed)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val onItemSelected: (HomeFeedItem) -> Unit = remember(onEvent) {
        { item -> item.toHomeEventOrNull()?.let(onEvent) }
    }

    ReportDrawnWhen { state.isFirstScreenSettled() }

    Box(modifier = Modifier.fillMaxSize()) {
        BaseScreen(
            isScroll = false,
            isLoading = !state.hasInitialContent(),
            loadingContent = { HomeMobileSkeleton() },
            error = state.error?.asString()?.let { ErrorItem(title = it, message = it) },
            onRetry = { onEvent(HomeState.Event.RetrySelected) },
            errorContent = state.error?.asString()?.let { message ->
                { _, retry ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MobileMessage(
                            title = message,
                            actionLabel = androidStringResource(CoreR.string.common_retry),
                            onAction = retry,
                            fillMaxSize = false,
                        )
                        val statusUrl = stringResource(Res.string.home_error_status_url)
                        TextButton(onClick = { context.openExternalUri(statusUrl) }) {
                            Text(
                                text = stringResource(
                                    Res.string.home_error_status_hint,
                                    statusUrl,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            },
        ) {
            val isOffline = LocalIsOffline.current
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(HomeState.Event.RefreshRequested) },
                modifier = Modifier.fillMaxSize(),
            ) {
                val listState = rememberLazyListState()
                listState.PinToEndOnViewportChange()
                LazyColumn(
                    state = listState,
                    // Без общего предела ширины: лента почти целиком из горизонтальных рядов, им
                    // ширина окна только на пользу. Ограничены лишь баннеры и кнопки внизу.
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_feed"),
                    contentPadding = PaddingValues(
                        top = 12.dp,
                        bottom = MobileBottomBarDefaults.rootContentBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    val feed = state.feed

                    // Плашки и поиск в одном item: иначе spacedBy(24) растягивает зазор между ними
                    item(key = "search") {
                        Column(modifier = Modifier.mobileContentMaxWidth()) {
                            OfflineBanner(isOffline = isOffline)
                            InfoBanner(message = state.statusMessage)
                            HomeMobileSearchBar(
                                onClick = { onEvent(HomeState.Event.SearchSelected) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(top = if (isOffline || state.statusMessage != null) 8.dp else 0.dp),
                            )
                        }
                    }

                    state.blocks.forEach { kind ->
                        when (kind) {
                            HomeBlockKind.HERO -> {
                                if (feed != null && feed.heroItems.isNotEmpty()) {
                                    item(key = "hero") {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            MobileSectionHeader(
                                                title = stringResource(Res.string.home_season_title),
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                            HomeHeroCarousel(
                                                items = feed.heroItems,
                                                onItemSelected = onItemSelected,
                                            )
                                        }
                                    }
                                }
                            }

                            HomeBlockKind.CONTINUE_WATCHING -> {
                                if (state.continueWatching.isNotEmpty()) {
                                    item(key = "continue_watching") {
                                        ContinueWatchingSection(
                                            entries = state.continueWatching,
                                            launchingAnimeId = state.launchingContinueWatchingAnimeId,
                                            onEntrySelected = {
                                                onEvent(HomeState.Event.ContinueWatchingSelected(it))
                                            },
                                            onEntryLongClick = { continueWatchingActionEntry = it },
                                        )
                                    }
                                }
                            }

                            HomeBlockKind.QUICK_ACTIONS -> {
                                item(key = "quick_actions") {
                                    HomeQuickActionsSection(
                                        title = stringResource(Res.string.home_mobile_more),
                                        scheduleTitle = stringResource(Res.string.home_mobile_schedule),
                                        reviewsTitle = stringResource(Res.string.home_mobile_reviews),
                                        onScheduleClick = { onEvent(HomeState.Event.ScheduleSelected) },
                                        onReviewsClick = { onEvent(HomeState.Event.ReviewsSelected) },
                                        modifier = Modifier.mobileContentMaxWidth(),
                                    )
                                }
                            }

                            else -> {
                                val section = kind.toSectionType()
                                    ?.let { type -> feed?.sections.orEmpty().firstOrNull { it.type == type } }
                                    ?.takeIf { it.items.isNotEmpty() }
                                if (section != null) {
                                    item(key = "section_${section.type.name}") {
                                        val isCollections = section.type == HomeFeedSectionType.COLLECTIONS
                                        val isRecommendations =
                                            section.type == HomeFeedSectionType.RECOMMENDATIONS
                                        val hasCatalog = isCollections || isRecommendations
                                        HomeFeedSectionRow(
                                            section = section,
                                            onItemSelected = onItemSelected,
                                            actionLabel = if (hasCatalog) {
                                                stringResource(Res.string.home_mobile_all)
                                            } else {
                                                null
                                            },
                                            onActionClick = when {
                                                isCollections -> {
                                                    { onEvent(HomeState.Event.CollectionsCatalogSelected) }
                                                }

                                                isRecommendations -> {
                                                    { onEvent(HomeState.Event.RecommendationsCatalogSelected) }
                                                }

                                                else -> null
                                            },
                                            // Управлять видимостью можно только рекомендациями.
                                            onItemLongClick = if (isRecommendations) {
                                                { item -> recommendationActionItem = item }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = MobileBottomBarDefaults.contentBottomPadding),
        )
    }

    recommendationActionItem?.let { item ->
        HomeRecommendationActionsSheet(
            title = item.title,
            onHide = {
                recommendationActionItem = null
                onEvent(HomeState.Event.RecommendationHideRequested(item.id))
            },
            onDismiss = { recommendationActionItem = null },
        )
    }

    continueWatchingActionEntry?.let { entry ->
        HomeContinueWatchingActionsSheet(
            title = entry.animeTitle,
            onDetails = {
                continueWatchingActionEntry = null
                onEvent(HomeState.Event.AnimeSelected(entry.animeId, entry.animeTitle))
            },
            onRemove = {
                continueWatchingActionEntry = null
                onEvent(HomeState.Event.ContinueWatchingRemoveRequested(entry))
            },
            onDismiss = { continueWatchingActionEntry = null },
        )
    }

    if (state.supportPromptVisible) {
        HomeSupportPromptDialog(
            onDismiss = { onEvent(HomeState.Event.SupportPromptDismissed) },
        )
    }

    if (state.communityPromptVisible) {
        HomeCommunityPromptDialog(
            onLater = { onEvent(HomeState.Event.CommunityPromptDismissed) },
            onJoin = { onEvent(HomeState.Event.CommunityPromptJoinClicked) },
        )
    }

    if (state.boostyPromptVisible) {
        HomeBoostyPromptDialog(
            onLater = { onEvent(HomeState.Event.BoostyPromptDismissed) },
            onSupport = { onEvent(HomeState.Event.BoostyPromptSupportClicked) },
        )
    }

    state.announcement?.let { announcement ->
        HomeAnnouncementDialog(
            title = announcement.title,
            message = announcement.message,
            buttonText = announcement.buttonText,
            onDismiss = { onEvent(HomeState.Event.AnnouncementDismissed) },
        )
    }
}
