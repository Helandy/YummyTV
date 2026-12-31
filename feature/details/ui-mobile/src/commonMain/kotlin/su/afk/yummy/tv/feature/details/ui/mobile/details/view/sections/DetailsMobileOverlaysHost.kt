package su.afk.yummy.tv.feature.details.ui.mobile.details.view.sections

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.NotificationPermissionGateHost
import su.afk.yummy.tv.core.designsystem.mobile.rememberNotificationPermissionGate
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_explanation_episode_push
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsInfoSheet
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.DetailsPickerSheets
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.SubscriptionsSignInSheet
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

@Composable
internal fun DetailsMobileOverlaysHost(
    state: DetailsState.State,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val notificationPermissionGate = rememberNotificationPermissionGate()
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
