package su.afk.yummy.tv.feature.details.ui.tv.details

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.motion.YummyMotion
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.tv.details.model.DetailsScreenState
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsBody
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsMinimalBody
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsTvSkeleton
import su.afk.yummy.tv.feature.details.ui.tv.details.view.LibraryListPickerOverlay
import su.afk.yummy.tv.feature.details.ui.tv.details.view.OtherTitlesDialog
import su.afk.yummy.tv.feature.details.ui.tv.details.view.SubscriptionsPickerOverlay
import su.afk.yummy.tv.feature.details.ui.tv.view.common.BalancerPickerOverlay
import su.afk.yummy.tv.feature.details.ui.tv.view.common.DetailsError
import su.afk.yummy.tv.feature.details.ui.tv.view.common.DubbingPickerOverlay
import java.io.IOException

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun DetailsTvScreenDefaultPreview() = ScreenPreviewTheme {
    DetailsTvScreen(DetailsState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(
    name = "Loading",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
private fun DetailsTvScreenLoadingPreview() = ScreenPreviewTheme {
    DetailsTvScreen(DetailsState.State(isLoading = true), emptyFlow()) {}
}

@Preview(
    name = "Error",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun DetailsTvScreenErrorPreview() = ScreenPreviewTheme {
    DetailsTvScreen(
        DetailsState.State(isLoading = false, error = UiText.Failure(IOException())),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DetailsTvScreen(

    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,

    ) {
    var restoreButtonFocusRequest by remember { mutableIntStateOf(0) }
    fun restoreButtonFocus() {
        restoreButtonFocusRequest += 1
    }

    fun dismissBalancerPicker() {
        onEvent(DetailsState.Event.BalancerPickerDismissed)
        restoreButtonFocus()
    }

    fun dismissLibraryListPicker() {
        onEvent(DetailsState.Event.LibraryListPickerDismissed)
        restoreButtonFocus()
    }

    fun dismissDubbingPicker() {
        onEvent(DetailsState.Event.DubbingPickerDismissed)
        restoreButtonFocus()
    }

    val error = state.error?.asString()
    val details = state.details
    val screenState = when {
        details != null -> DetailsScreenState.Content
        error != null -> DetailsScreenState.Error
        else -> DetailsScreenState.Loading
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("details_root"),
    ) {
        Crossfade(
            targetState = screenState,
            animationSpec = tween(durationMillis = YummyMotion.Medium),
            label = "detailsScreenState",
        ) { target ->
            when (target) {
                DetailsScreenState.Loading -> DetailsTvSkeleton()
                DetailsScreenState.Error -> DetailsError(
                    message = error.orEmpty(),
                    onRetry = { onEvent(DetailsState.Event.RetrySelected) },
                )

                DetailsScreenState.Content -> if (details != null) {
                    if (state.minimalDetails) {
                        DetailsMinimalBody(
                            state = state,
                            details = details,
                            videosState = state.videosState,
                            isWatchLoading = state.isWatchLaunchPending || state.isWatchDataLoading,
                            watchProgress = state.watchProgress,
                            isInLibrary = state.isInLibrary,
                            isFavorite = state.isFavorite,
                            libraryList = state.libraryList,
                            userRating = state.userRating,
                            canSubscribe = state.isSignedIn,
                            restoreButtonFocusRequest = restoreButtonFocusRequest,
                            onEvent = onEvent,
                            onWatchSelected = { onEvent(DetailsState.Event.WatchSelected) },
                            onWatchLongClick = { onEvent(DetailsState.Event.WatchLongClicked(it)) },
                            onLibraryToggle = { onEvent(DetailsState.Event.LibraryToggled) },
                            onFavoriteToggle = { onEvent(DetailsState.Event.FavoriteToggled) },
                            onSubscriptionsSelected = { onEvent(DetailsState.Event.SubscriptionsSelected) },
                            onFullDetailsSelected = { onEvent(DetailsState.Event.FullDetailsSelected) },
                            onEpisodesSelected = { onEvent(DetailsState.Event.EpisodesSelected) },
                            onTrailersSelected = { onEvent(DetailsState.Event.TrailersSelected) },
                            onSimilarSelected = { onEvent(DetailsState.Event.SimilarSelected) },
                            onViewingOrderSelected = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                            onScreenshotsSelected = { onEvent(DetailsState.Event.ScreenshotsSelected) },
                            onRatingScreenSelected = { onEvent(DetailsState.Event.RatingScreenSelected) },
                            onCollectionsSelected = { onEvent(DetailsState.Event.CollectionsSelected) },
                            onCommentsSelected = { onEvent(DetailsState.Event.CommentsSelected) },
                            onReviewsSelected = { onEvent(DetailsState.Event.ReviewsSelected) },
                            onBloggerVideosSelected = { onEvent(DetailsState.Event.BloggerVideosSelected) },
                            onRandomAnimeSelected = if (state.isRandomAnimeEnabled) {
                                { onEvent(DetailsState.Event.RandomAnimeSelected) }
                            } else {
                                null
                            },
                            isRandomAnimeLoading = state.isRandomAnimeLoading,
                        )
                    } else {
                        DetailsBody(
                            state = state,
                            details = details,
                            videosState = state.videosState,
                            isWatchLoading = state.isWatchLaunchPending || state.isWatchDataLoading,
                            watchProgress = state.watchProgress,
                            isInLibrary = state.isInLibrary,
                            isFavorite = state.isFavorite,
                            libraryList = state.libraryList,
                            userRating = state.userRating,
                            canSubscribe = state.isSignedIn,
                            restoreButtonFocusRequest = restoreButtonFocusRequest,
                            onEvent = onEvent,
                            onWatchSelected = { onEvent(DetailsState.Event.WatchSelected) },
                            onWatchLongClick = { onEvent(DetailsState.Event.WatchLongClicked(it)) },
                            onLibraryToggle = { onEvent(DetailsState.Event.LibraryToggled) },
                            onFavoriteToggle = { onEvent(DetailsState.Event.FavoriteToggled) },
                            onSubscriptionsSelected = { onEvent(DetailsState.Event.SubscriptionsSelected) },
                            onFullDetailsSelected = { onEvent(DetailsState.Event.FullDetailsSelected) },
                            onEpisodesSelected = { onEvent(DetailsState.Event.EpisodesSelected) },
                            onTrailersSelected = { onEvent(DetailsState.Event.TrailersSelected) },
                            onSimilarSelected = { onEvent(DetailsState.Event.SimilarSelected) },
                            onViewingOrderSelected = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                            onScreenshotsSelected = { onEvent(DetailsState.Event.ScreenshotsSelected) },
                            onRatingScreenSelected = { onEvent(DetailsState.Event.RatingScreenSelected) },
                            onCollectionsSelected = { onEvent(DetailsState.Event.CollectionsSelected) },
                            onCommentsSelected = { onEvent(DetailsState.Event.CommentsSelected) },
                            onReviewsSelected = { onEvent(DetailsState.Event.ReviewsSelected) },
                            onBloggerVideosSelected = { onEvent(DetailsState.Event.BloggerVideosSelected) },
                            onInfoSelected = { onEvent(DetailsState.Event.InfoSelected) },
                            onRandomAnimeSelected = if (state.isRandomAnimeEnabled) {
                                { onEvent(DetailsState.Event.RandomAnimeSelected) }
                            } else {
                                null
                            },
                            isRandomAnimeLoading = state.isRandomAnimeLoading,
                        )
                    }
                }
            }
        }

        val balancerPicker = state.pendingBalancerSelection
        BackHandler(enabled = balancerPicker != null) {
            dismissBalancerPicker()
        }
        if (balancerPicker != null) {
            BalancerPickerOverlay(
                picker = balancerPicker,
                onConfirmed = { option -> onEvent(DetailsState.Event.BalancerConfirmed(option.video)) },
                onStarToggled = { option -> onEvent(DetailsState.Event.BalancerStarToggled(option.playerName)) },
                onDismiss = ::dismissBalancerPicker,
            )
        }

        if (state.showInfoSheet) {
            details?.let { anime ->
                OtherTitlesDialog(
                    titles = (listOf(anime.title) + anime.otherTitles).filter(String::isNotBlank).distinct(),
                    onDismiss = { onEvent(DetailsState.Event.InfoDismissed) },
                )
            }
        }

        val dubbingPicker = state.pendingDubbingSelection
        BackHandler(enabled = dubbingPicker != null) {
            dismissDubbingPicker()
        }
        if (dubbingPicker != null) {
            DubbingPickerOverlay(
                selection = dubbingPicker,
                onSelected = { option -> onEvent(DetailsState.Event.DubbingSelected(option.video)) },
                onStarToggled = { option -> onEvent(DetailsState.Event.DubbingStarToggled(option.item.name)) },
                onDismiss = ::dismissDubbingPicker,
            )
        }

        BackHandler(enabled = state.showLibraryListPicker) {
            dismissLibraryListPicker()
        }
        if (state.showLibraryListPicker) {
            LibraryListPickerOverlay(
                onConfirmed = { list ->
                    onEvent(DetailsState.Event.LibraryListSelected(list))
                    restoreButtonFocus()
                },
                onDismiss = ::dismissLibraryListPicker,
            )
        }

        BackHandler(enabled = state.showSubscriptionsPicker) {
            onEvent(DetailsState.Event.SubscriptionsDismissed)
            restoreButtonFocus()
        }
        if (state.showSubscriptionsPicker) {
            SubscriptionsPickerOverlay(
                subscriptions = state.subscriptions,
                isLoading = state.isSubscriptionsLoading,
                onToggle = { key -> onEvent(DetailsState.Event.SubscriptionToggled(key)) },
                onDismiss = {
                    onEvent(DetailsState.Event.SubscriptionsDismissed)
                    restoreButtonFocus()
                },
            )
        }
    }
}
