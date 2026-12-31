package su.afk.yummy.tv.feature.home.ui.tv

import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.components.InfoBanner
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.focus.TvStatePlaceholder
import su.afk.yummy.tv.core.designsystem.focus.rememberTvStateFocusHandoff
import su.afk.yummy.tv.core.designsystem.focus.tvFocusablePlaceholder
import su.afk.yummy.tv.core.designsystem.focus.tvStateFocusTracking
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.motion.rememberStateChangeFade
import su.afk.yummy.tv.core.designsystem.motion.stateChangeFade
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeAnnouncementDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeBoostyPromptDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeCommunityPromptDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeDashboard
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeError
import su.afk.yummy.tv.feature.home.ui.tv.view.HomePreviewChannelPromptDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeSupportPromptDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeTvSkeleton
import su.afk.yummy.tv.feature.home.ui.tv.view.TvContinueWatchingRemoveDialog
import su.afk.yummy.tv.feature.home.ui.tv.view.TvRecommendationActionsDialog
import su.afk.yummy.tv.feature.home.utils.hasInitialContent
import su.afk.yummy.tv.feature.home.utils.isFirstScreenSettled
import java.io.IOException

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun HomeTvScreenDefaultPreview() = ScreenPreviewTheme {
    HomeTvScreen(
        HomeState.State(isLoading = false, isContinueWatchingLoaded = true),
        emptyFlow(),
    ) {}
}

@Composable
@Preview(
    name = "Loading",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
private fun HomeTvScreenLoadingPreview() = ScreenPreviewTheme {
    HomeTvScreen(HomeState.State(isLoading = true), emptyFlow()) {}
}

@Preview(
    name = "Error",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun HomeTvScreenErrorPreview() = ScreenPreviewTheme {
    HomeTvScreen(
        HomeState.State(
            isLoading = false,
            isContinueWatchingLoaded = true,
            error = UiText.Failure(IOException()),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeTvScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val context = LocalContext.current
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

            // На ТВ откат недоступен — показываем обычное уведомление.
            is HomeState.Effect.ShowRecommendationUndo -> {
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
            }

            is HomeState.Effect.ShowContinueWatchingUndo -> {
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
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

    val onItemSelected: (String, HomeFeedItem) -> Unit = remember(onEvent) {
        { _, item -> item.toHomeEventOrNull()?.let(onEvent) }
    }

    ReportDrawnWhen { state.isFirstScreenSettled() }

    val error = state.error?.asString()
    val feed = state.feed
    val focusHandoff = rememberTvStateFocusHandoff(
        placeholder = when {
            error != null -> TvStatePlaceholder.Error
            feed == null || !state.hasInitialContent() -> TvStatePlaceholder.Loading
            else -> null
        },
    )
    // Плашка «нет сети» живёт на уровне экрана, а не внутри рядов дашборда: иначе она пропадает
    // там, где рядов нет — на ошибке, на загрузке и в пустой ленте.
    Column {
        OfflineBanner(
            isOffline = LocalIsOffline.current,
            modifier = Modifier.padding(horizontal = TvScreenPadding.Horizontal - 16.dp),
        )
        InfoBanner(
            message = state.statusMessage,
            modifier = Modifier.padding(horizontal = TvScreenPadding.Horizontal - 16.dp),
        )
        val contentFade = rememberStateChangeFade(error == null && feed != null && state.hasInitialContent())
        when {
            error != null -> HomeError(
                message = error,
                onRetry = { onEvent(HomeState.Event.RetrySelected) },
                retryFocusRequester = focusHandoff.placeholderFocusRequester,
                modifier = Modifier.tvStateFocusTracking(focusHandoff, TvStatePlaceholder.Error),
            )

            feed == null || !state.hasInitialContent() -> HomeTvSkeleton(
                modifier = Modifier.tvFocusablePlaceholder(focusHandoff),
            )

            else -> Box(
                Modifier
                    .fillMaxSize()
                    .stateChangeFade(contentFade),
            ) {
                HomeDashboard(
                    feed = feed,
                    blocks = state.blocks,
                    continueWatching = state.continueWatching,
                    launchingContinueWatchingAnimeId = state.launchingContinueWatchingAnimeId,
                    requestInitialFocus = focusHandoff.shouldFocusContent,
                    onInitialFocusHandled = focusHandoff::onContentFocused,
                    onContinueWatchingSelected = { entry ->
                        onEvent(HomeState.Event.ContinueWatchingSelected(entry))
                    },
                    onContinueWatchingLongClick = { entry -> continueWatchingActionEntry = entry },
                    onItemSelected = onItemSelected,
                    onRecommendationLongClick = { item -> recommendationActionItem = item },
                )
            }
        }
    }

    recommendationActionItem?.let { item ->
        TvRecommendationActionsDialog(
            title = item.title,
            onHide = {
                recommendationActionItem = null
                onEvent(HomeState.Event.RecommendationHideRequested(item.id))
            },
            onDismiss = { recommendationActionItem = null },
        )
    }

    continueWatchingActionEntry?.let { entry ->
        TvContinueWatchingRemoveDialog(
            title = entry.animeTitle,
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
        )
    }

    if (state.boostyPromptVisible) {
        HomeBoostyPromptDialog(
            onLater = { onEvent(HomeState.Event.BoostyPromptDismissed) },
        )
    }

    if (state.previewChannelPromptVisible) {
        HomePreviewChannelPromptDialog(
            onAccept = { onEvent(HomeState.Event.PreviewChannelPromptAccepted) },
            onDismiss = { onEvent(HomeState.Event.PreviewChannelPromptDismissed) },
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
