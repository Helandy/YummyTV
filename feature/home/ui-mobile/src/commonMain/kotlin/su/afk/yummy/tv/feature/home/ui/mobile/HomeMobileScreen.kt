package su.afk.yummy.tv.feature.home.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.InfoBanner
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.scroll.PinToEndOnViewportChange
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.PlatformReportDrawnWhen
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_mobile_recommendation_undo
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeMobileSearchBar
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeMobileSkeleton
import su.afk.yummy.tv.feature.home.ui.mobile.view.feed.HomeMobileErrorContent
import su.afk.yummy.tv.feature.home.ui.mobile.view.feed.HomeMobileOverlaysHost
import su.afk.yummy.tv.feature.home.ui.mobile.view.feed.homeMobileFeedBlocks
import su.afk.yummy.tv.feature.home.utils.hasInitialContent
import su.afk.yummy.tv.feature.home.utils.isFirstScreenSettled

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeMobileScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val openUrl = rememberPlatformOpenUrl()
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
            is HomeState.Effect.ShowToast -> showToast(event.message.effectText())
            is HomeState.Effect.OpenUri -> openUrl(event.uri)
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

    PlatformReportDrawnWhen { state.isFirstScreenSettled() }

    Box(modifier = Modifier.fillMaxSize()) {
        BaseScreen(
            isScroll = false,
            isLoading = !state.hasInitialContent(),
            loadingContent = { HomeMobileSkeleton() },
            error = state.error?.asString()?.let { ErrorItem(title = it, message = it) },
            onRetry = { onEvent(HomeState.Event.RetrySelected) },
            errorContent = state.error?.asString()?.let { message ->
                { _, retry ->
                    HomeMobileErrorContent(
                        message = message,
                        onRetry = retry,
                        onOpenStatusUrl = openUrl,
                    )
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

                    homeMobileFeedBlocks(
                        state = state,
                        onItemSelected = onItemSelected,
                        onRecommendationLongClick = { recommendationActionItem = it },
                        onContinueWatchingLongClick = { continueWatchingActionEntry = it },
                        onEvent = onEvent,
                    )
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

    HomeMobileOverlaysHost(
        state = state,
        recommendationActionItem = recommendationActionItem,
        continueWatchingActionEntry = continueWatchingActionEntry,
        onDismissRecommendationAction = { recommendationActionItem = null },
        onDismissContinueWatchingAction = { continueWatchingActionEntry = null },
        onEvent = onEvent,
    )
}
