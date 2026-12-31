package su.afk.yummy.tv.feature.home.ui.mobile.view.feed

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeAnnouncementDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeBoostyPromptDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeCommunityPromptDialog
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeContinueWatchingActionsSheet
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeRecommendationActionsSheet
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeSupportPromptDialog

@Composable
internal fun HomeMobileOverlaysHost(
    state: HomeState.State,
    recommendationActionItem: HomeFeedItem?,
    continueWatchingActionEntry: HomeContinueWatchingItem?,
    onDismissRecommendationAction: () -> Unit,
    onDismissContinueWatchingAction: () -> Unit,
    onEvent: (HomeState.Event) -> Unit,
) {
    recommendationActionItem?.let { item ->
        HomeRecommendationActionsSheet(
            title = item.title,
            onHide = {
                onDismissRecommendationAction()
                onEvent(HomeState.Event.RecommendationHideRequested(item.id))
            },
            onDismiss = onDismissRecommendationAction,
        )
    }

    continueWatchingActionEntry?.let { entry ->
        HomeContinueWatchingActionsSheet(
            title = entry.animeTitle,
            onDetails = {
                onDismissContinueWatchingAction()
                onEvent(HomeState.Event.AnimeSelected(entry.animeId, entry.animeTitle))
            },
            onRemove = {
                onDismissContinueWatchingAction()
                onEvent(HomeState.Event.ContinueWatchingRemoveRequested(entry))
            },
            onDismiss = onDismissContinueWatchingAction,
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
