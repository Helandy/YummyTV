package su.afk.yummy.tv.feature.details.ui.tv.details.view.bar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoCameraFront
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.model.DetailsWatchRestart
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_add_favorite
import su.afk.yummy.tv.feature.details.resources.details_add_library
import su.afk.yummy.tv.feature.details.resources.details_blogger_videos
import su.afk.yummy.tv.feature.details.resources.details_collections_button
import su.afk.yummy.tv.feature.details.resources.details_comments
import su.afk.yummy.tv.feature.details.resources.details_comments_count
import su.afk.yummy.tv.feature.details.resources.details_continue_episode
import su.afk.yummy.tv.feature.details.resources.details_episodes
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.resources.details_loading_episodes
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_reviews
import su.afk.yummy.tv.feature.details.resources.details_reviews_count
import su.afk.yummy.tv.feature.details.resources.details_screenshots_title
import su.afk.yummy.tv.feature.details.resources.details_similar
import su.afk.yummy.tv.feature.details.resources.details_subscriptions
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.resources.details_viewing_order
import su.afk.yummy.tv.feature.details.resources.details_watch
import su.afk.yummy.tv.feature.details.resources.details_watch_again
import su.afk.yummy.tv.feature.details.resources.details_watch_not_found
import su.afk.yummy.tv.feature.details.resources.details_watch_restart
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ButtonData
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ButtonStyle
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.label
import su.afk.yummy.tv.feature.details.utils.statusColor
import su.afk.yummy.tv.feature.details.utils.statusIcon

internal val PrimaryDetailsActions = setOf(
    DetailsButtonAction.WATCH,
    DetailsButtonAction.LIBRARY,
    DetailsButtonAction.FAVORITE,
)
internal val LabeledDetailsActions = setOf(
    DetailsButtonAction.EPISODES,
    DetailsButtonAction.SUBSCRIPTIONS,
)

@Composable
internal fun buildDetailsBarButtons(
    details: AnimeDetails,
    hasScreenshots: Boolean,
    isInLibrary: Boolean,
    isFavorite: Boolean,
    libraryList: UserAnimeList?,
    videosState: VideosUiState,
    isWatchLoading: Boolean,
    watchRestart: DetailsWatchRestart?,
    continueEpisode: String?,
    canSubscribe: Boolean,
    hiddenActions: Set<DetailsButtonAction>,
    onWatchSelected: () -> Unit,
    onLibraryToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onSubscriptionsSelected: () -> Unit,
    onDetailsSelected: () -> Unit,
    onEpisodesSelected: () -> Unit,
    onTrailersSelected: () -> Unit,
    onSimilarSelected: () -> Unit,
    onViewingOrderSelected: () -> Unit,
    onScreenshotsSelected: () -> Unit,
    onRatingSelected: () -> Unit,
    onCollectionsSelected: () -> Unit,
    onCommentsSelected: () -> Unit,
    onReviewsSelected: () -> Unit,
    onBloggerVideosSelected: () -> Unit,
    onRandomAnimeSelected: (() -> Unit)?,
    isRandomAnimeLoading: Boolean,
): List<ButtonData> {
    val watchLabel = when {
        isWatchLoading -> stringResource(Res.string.details_loading_episodes)
        videosState is VideosUiState.Empty -> stringResource(Res.string.details_watch_not_found)
        watchRestart == DetailsWatchRestart.Restart -> stringResource(Res.string.details_watch_restart)
        watchRestart == DetailsWatchRestart.Again -> stringResource(Res.string.details_watch_again)
        continueEpisode != null -> stringResource(Res.string.details_continue_episode, continueEpisode)
        else -> stringResource(Res.string.details_watch)
    }

    val activeList = libraryList ?: UserAnimeList.WATCHING
    val watchButton = ButtonData(
        action = DetailsButtonAction.WATCH,
        label = watchLabel,
        icon = Icons.Filled.PlayArrow,
        style = ButtonStyle.Filled,
        onClick = onWatchSelected,
        enabled = !isWatchLoading,
    )
    val libraryButton = ButtonData(
        action = DetailsButtonAction.LIBRARY,
        label = if (isInLibrary) activeList.label() else stringResource(Res.string.details_add_library),
        icon = if (isInLibrary) activeList.statusIcon() else Icons.AutoMirrored.Filled.PlaylistAdd,
        style = if (isInLibrary) ButtonStyle.Outlined else ButtonStyle.Normal,
        onClick = onLibraryToggle,
        overrideColor = if (isInLibrary) activeList.statusColor() else null,
    )
    val favoriteButton = ButtonData(
        action = DetailsButtonAction.FAVORITE,
        label = stringResource(Res.string.details_add_favorite),
        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        style = if (isFavorite) ButtonStyle.Outlined else ButtonStyle.Normal,
        onClick = onFavoriteToggle,
        overrideColor = if (isFavorite) YummySemanticColors.StatusFavorite else null,
    )

    val secondaryButtons = buildSecondaryButtons(
        details = details,
        hasScreenshots = hasScreenshots,
        canSubscribe = canSubscribe,
        onEpisodesSelected = onEpisodesSelected,
        onSubscriptionsSelected = onSubscriptionsSelected,
        onDetailsSelected = onDetailsSelected,
        onTrailersSelected = onTrailersSelected,
        onSimilarSelected = onSimilarSelected,
        onViewingOrderSelected = onViewingOrderSelected,
        onRatingSelected = onRatingSelected,
        onCollectionsSelected = onCollectionsSelected,
        onCommentsSelected = onCommentsSelected,
        onReviewsSelected = onReviewsSelected,
        onBloggerVideosSelected = onBloggerVideosSelected,
        onScreenshotsSelected = onScreenshotsSelected,
    )

    // Кубик не входит в настраиваемый порядок: он есть только на деталке из кубика каталога и всегда последний.
    val randomButtons = if (onRandomAnimeSelected != null) {
        listOf(
            ButtonData(
                action = DetailsButtonAction.RANDOM_ANIME,
                label = stringResource(Res.string.details_random_anime),
                icon = Icons.Filled.Casino,
                style = ButtonStyle.Normal,
                onClick = onRandomAnimeSelected,
                enabled = !isRandomAnimeLoading,
            ),
        )
    } else {
        emptyList()
    }

    val availableButtons = (listOf(watchButton, libraryButton, favoriteButton) + secondaryButtons + randomButtons)
        .associateBy { it.action }
    val order = DetailsButtonAction.defaultOrder.filterNot { it in hiddenActions } + randomButtons.map { it.action }
    return order.mapNotNull { availableButtons[it] }
}

@Composable
private fun buildSecondaryButtons(
    details: AnimeDetails,
    hasScreenshots: Boolean,
    canSubscribe: Boolean,
    onEpisodesSelected: () -> Unit,
    onSubscriptionsSelected: () -> Unit,
    onDetailsSelected: () -> Unit,
    onTrailersSelected: () -> Unit,
    onSimilarSelected: () -> Unit,
    onViewingOrderSelected: () -> Unit,
    onRatingSelected: () -> Unit,
    onCollectionsSelected: () -> Unit,
    onCommentsSelected: () -> Unit,
    onReviewsSelected: () -> Unit,
    onBloggerVideosSelected: () -> Unit,
    onScreenshotsSelected: () -> Unit,
): List<ButtonData> {
    val commentsBadge = details.commentsCount.takeIf { it > 0 }?.toCompactCount()
    val reviewsBadge = details.reviewsCount.takeIf { it > 0 }?.toCompactCount()
    return buildList {
        add(
            ButtonData(
                DetailsButtonAction.EPISODES,
                stringResource(Res.string.details_episodes),
                Icons.Filled.VideoLibrary,
                ButtonStyle.Normal,
                onEpisodesSelected,
            ),
        )
        if (canSubscribe) {
            add(
                ButtonData(
                    action = DetailsButtonAction.SUBSCRIPTIONS,
                    label = stringResource(Res.string.details_subscriptions),
                    icon = Icons.Filled.Notifications,
                    style = ButtonStyle.Normal,
                    onClick = onSubscriptionsSelected,
                ),
            )
        }
        add(
            ButtonData(
                DetailsButtonAction.FULL_DETAILS,
                stringResource(Res.string.details_full_details),
                Icons.Filled.Info,
                ButtonStyle.Normal,
                onDetailsSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.TRAILERS,
                stringResource(Res.string.details_trailers),
                Icons.Filled.Movie,
                ButtonStyle.Normal,
                onTrailersSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.SIMILAR,
                stringResource(Res.string.details_similar),
                Icons.Filled.AutoAwesome,
                ButtonStyle.Normal,
                onSimilarSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.VIEWING_ORDER,
                stringResource(Res.string.details_viewing_order),
                Icons.Filled.FormatListNumbered,
                ButtonStyle.Normal,
                onViewingOrderSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.RATING,
                stringResource(Res.string.details_rating_button),
                Icons.Filled.Star,
                ButtonStyle.Normal,
                onRatingSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.COLLECTIONS,
                stringResource(Res.string.details_collections_button),
                Icons.Filled.CollectionsBookmark,
                ButtonStyle.Normal,
                onCollectionsSelected,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.COMMENTS,
                if (commentsBadge != null) {
                    stringResource(Res.string.details_comments_count, commentsBadge)
                } else {
                    stringResource(Res.string.details_comments)
                },
                Icons.AutoMirrored.Filled.Comment,
                ButtonStyle.Normal,
                onCommentsSelected,
                badge = commentsBadge,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.REVIEWS,
                if (details.reviewsCount > 0) {
                    stringResource(Res.string.details_reviews_count, details.reviewsCount)
                } else {
                    stringResource(Res.string.details_reviews)
                },
                Icons.Filled.RateReview,
                ButtonStyle.Normal,
                onReviewsSelected,
                badge = reviewsBadge,
            ),
        )
        add(
            ButtonData(
                DetailsButtonAction.BLOGGER_VIDEOS,
                stringResource(Res.string.details_blogger_videos),
                Icons.Filled.VideoCameraFront,
                ButtonStyle.Normal,
                onBloggerVideosSelected,
            ),
        )
        if (hasScreenshots) {
            add(
                ButtonData(
                    DetailsButtonAction.SCREENSHOTS,
                    stringResource(Res.string.details_screenshots_title),
                    Icons.Filled.PhotoLibrary,
                    ButtonStyle.Normal,
                    onScreenshotsSelected,
                ),
            )
        }
    }
}
