package su.afk.yummy.tv.feature.details

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.account.model.UserAnimeList

internal class DetailsAnalytics(private val tracker: AnalyticsTracker) {
    /**
     * Пользователь открыл экран деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл полный текст описания как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventFullScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_FULL_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл список эпизодов как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventEpisodesScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_EPISODES_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл озвучки эпизода как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventEpisodeDubbingsScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_EPISODE_DUBBINGS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл подписки как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventSubscriptionsScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_SUBSCRIPTIONS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл трейлеры как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventTrailersScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_TRAILERS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл похожие аниме как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventSimilarScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_SIMILAR_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл порядок просмотра как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventViewingOrderScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_VIEWING_ORDER_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл скриншоты как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventScreenshotsScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_SCREENSHOTS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл оценку как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRatingScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_RATING_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл коллекции с аниме как отдельный экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventCollectionsScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_COLLECTIONS_SCREEN_OPENED, animeId, animeName = animeName)
    }

    /**
     * Пользователь повторил загрузку экрана деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsRetry(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_RETRY, animeId, animeName = animeName)
    }

    /**
     * Ошибка загрузки экрана деталей.
     */
    fun eventDetailsLoadError(throwable: Throwable) {
        tracker.reportError(
            groupIdentifier = ERROR_DETAILS_LOAD,
            message = "DetailsViewModel: ${throwable::class.qualifiedName ?: throwable.analyticsType()}",
            throwable = throwable,
        )
    }

    /**
     * Пользователь нажал основную кнопку просмотра на экране деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsWatchSelected(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_WATCH_SELECTED, animeId, animeName = animeName)
    }

    /**
     * Пользователь выбрал связанное аниме на экране деталей.
     *
     * Параметры: anime_id, anime_name, target_anime_id, target_anime_name.
     */
    fun eventDetailsAnimeSelected(
        animeId: Int,
        targetAnimeId: Int,
        animeName: String? = null,
        targetAnimeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_DETAILS_ANIME_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(
                PARAM_TARGET_ANIME_ID to targetAnimeId,
                PARAM_TARGET_ANIME_NAME to targetAnimeName,
            ),
        )
    }

    /**
     * Пользователь подтвердил выбранный балансер на экране деталей.
     *
     * Параметры: anime_id, anime_name, video_id, player, player_id, dubbing, episode.
     */
    fun eventDetailsBalancerConfirmed(
        animeId: Int,
        video: AnimeVideo,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_DETAILS_BALANCER_CONFIRMED,
            animeId = animeId,
            animeName = animeName,
            params = videoParams(video),
        )
    }

    /**
     * Пользователь выбрал список библиотеки для аниме.
     *
     * Параметры: anime_id, anime_name, list.
     */
    fun eventDetailsLibraryListSelected(
        animeId: Int,
        list: UserAnimeList,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_DETAILS_LIBRARY_LIST_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_LIST to list.name.lowercase()),
        )
    }

    /**
     * Пользователь открыл постер на весь экран.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsPosterClicked(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_POSTER_CLICKED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл комментарии с экрана деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsCommentsSelected(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_COMMENTS_SELECTED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл отдельный экран подписок с мобильного экрана деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsSubscriptionsMobileSelected(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_SUBSCRIPTIONS_MOBILE_SELECTED, animeId, animeName = animeName)
    }

    /**
     * Пользователь открыл выбор подписок внутри TV экрана деталей.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventDetailsSubscriptionsTvSelected(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_DETAILS_SUBSCRIPTIONS_TV_SELECTED, animeId, animeName = animeName)
    }

    /**
     * Пользователь изменил подписку внутри TV экрана деталей.
     *
     * Параметры: anime_id, anime_name, video_id, target_state.
     */
    fun eventDetailsSubscriptionTvToggled(
        animeId: Int,
        videoId: Int,
        targetState: Boolean,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_DETAILS_SUBSCRIPTION_TV_TOGGLED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(
                PARAM_VIDEO_ID to videoId,
                PARAM_TARGET_STATE to targetState,
            ),
        )
    }

    /**
     * Пользователь повторил загрузку коллекций аниме.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventCollectionsRetry(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_COLLECTIONS_RETRY, animeId, animeName = animeName)
    }

    /**
     * Ошибка загрузки коллекций аниме.
     */
    fun eventCollectionsLoadError(throwable: Throwable) {
        tracker.reportError(
            groupIdentifier = ERROR_COLLECTIONS_LOAD,
            message = "CollectionsViewModel: ${throwable.analyticsType()}",
            throwable = throwable,
        )
    }

    /**
     * Пользователь выбрал коллекцию со страницы коллекций аниме.
     *
     * Параметры: anime_id, anime_name, collection_id.
     */
    fun eventCollectionsCollectionSelected(
        animeId: Int,
        collectionId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_COLLECTIONS_COLLECTION_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_COLLECTION_ID to collectionId),
        )
    }

    /**
     * Пользователь повторил загрузку экрана подписок.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventSubscriptionsRetry(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_SUBSCRIPTIONS_RETRY, animeId, animeName = animeName)
    }

    /**
     * Ошибка загрузки экрана подписок.
     */
    fun eventSubscriptionsLoadError(throwable: Throwable) {
        tracker.reportError(
            groupIdentifier = ERROR_SUBSCRIPTIONS_LOAD,
            message = "SubscriptionsViewModel: ${throwable.analyticsType()}",
            throwable = throwable,
        )
    }

    /**
     * Пользователь изменил подписку на отдельном экране подписок.
     *
     * Параметры: anime_id, anime_name, video_id, target_state.
     */
    fun eventSubscriptionsSubscriptionToggled(
        animeId: Int,
        videoId: Int,
        targetState: Boolean,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_SUBSCRIPTIONS_SUBSCRIPTION_TOGGLED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(
                PARAM_VIDEO_ID to videoId,
                PARAM_TARGET_STATE to targetState,
            ),
        )
    }

    /**
     * Пользователь выбрал видео на экране эпизодов.
     *
     * Параметры: anime_id, anime_name, video_id.
     */
    fun eventEpisodesVideoSelected(
        animeId: Int,
        videoId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_EPISODES_VIDEO_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_VIDEO_ID to videoId),
        )
    }

    /**
     * Пользователь подтвердил балансер на экране эпизодов.
     *
     * Параметры: anime_id, anime_name, video_id, player, player_id, dubbing, episode.
     */
    fun eventEpisodesBalancerConfirmed(
        animeId: Int,
        video: AnimeVideo,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_EPISODES_BALANCER_CONFIRMED,
            animeId = animeId,
            animeName = animeName,
            params = videoParams(video),
        )
    }

    /**
     * В списке балансеров на экране деталей показан неподдерживаемый плеер.
     *
     * Параметры: anime_id, anime_name, episode, player.
     */
    fun eventDetailsUnsupportedPlayerShown(
        animeId: Int,
        episode: String,
        playerName: String,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_DETAILS_UNSUPPORTED_PLAYER_SHOWN,
            animeId = animeId,
            animeName = animeName,
            params = unsupportedPlayerParams(episode, playerName),
        )
    }

    /**
     * В списке балансеров на экране эпизодов показан неподдерживаемый плеер.
     *
     * Параметры: anime_id, anime_name, episode, player.
     */
    fun eventEpisodesUnsupportedPlayerShown(
        animeId: Int,
        episode: String,
        playerName: String,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_EPISODES_UNSUPPORTED_PLAYER_SHOWN,
            animeId = animeId,
            animeName = animeName,
            params = unsupportedPlayerParams(episode, playerName),
        )
    }

    /**
     * Пользователь повторил загрузку полного описания.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventFullRetry(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_FULL_RETRY, animeId, animeName = animeName)
    }

    /**
     * Пользователь выбрал аниме из порядка просмотра.
     *
     * Параметры: anime_id, anime_name, target_anime_id, target_anime_name.
     */
    fun eventViewingOrderAnimeSelected(
        animeId: Int,
        targetAnimeId: Int,
        animeName: String? = null,
        targetAnimeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_VIEWING_ORDER_ANIME_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(
                PARAM_TARGET_ANIME_ID to targetAnimeId,
                PARAM_TARGET_ANIME_NAME to targetAnimeName,
            ),
        )
    }

    /**
     * Пользователь выбрал похожее аниме.
     *
     * Параметры: anime_id, anime_name, target_anime_id, target_anime_name.
     */
    fun eventSimilarAnimeSelected(
        animeId: Int,
        targetAnimeId: Int,
        animeName: String? = null,
        targetAnimeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_SIMILAR_ANIME_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(
                PARAM_TARGET_ANIME_ID to targetAnimeId,
                PARAM_TARGET_ANIME_NAME to targetAnimeName,
            ),
        )
    }

    /**
     * Пользователь переключил источник похожих аниме.
     *
     * Параметры: anime_id, anime_name, from_ai.
     */
    fun eventSimilarSourceSelected(
        animeId: Int,
        fromAi: Boolean,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_SIMILAR_SOURCE_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_FROM_AI to fromAi),
        )
    }

    /**
     * Пользователь выбрал скриншот.
     *
     * Параметры: anime_id, anime_name, selected_index.
     */
    fun eventScreenshotsScreenshotSelected(
        animeId: Int,
        selectedIndex: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_SCREENSHOTS_SCREENSHOT_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_SELECTED_INDEX to selectedIndex),
        )
    }

    /**
     * Пользователь повторил загрузку экрана оценки.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRatingRetry(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_RATING_RETRY, animeId, animeName = animeName)
    }

    /**
     * Ошибка загрузки экрана оценки.
     */
    fun eventRatingLoadError(throwable: Throwable) {
        tracker.reportError(
            groupIdentifier = ERROR_RATING_LOAD,
            message = "RatingViewModel: ${throwable.analyticsType()}",
            throwable = throwable,
        )
    }

    /**
     * Пользователь выбрал оценку аниме.
     *
     * Параметры: anime_id, anime_name, rating.
     */
    fun eventRatingSelected(
        animeId: Int,
        rating: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(
            eventName = EVENT_RATING_RATING_SELECTED,
            animeId = animeId,
            animeName = animeName,
            params = analyticsParamsOf(PARAM_RATING to rating),
        )
    }

    /**
     * Пользователь удалил свою оценку аниме.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRatingDeleted(
        animeId: Int,
        animeName: String? = null,
    ) {
        eventWithAnime(EVENT_RATING_RATING_DELETED, animeId, animeName = animeName)
    }

    private fun eventWithAnime(
        eventName: String,
        animeId: Int,
        animeName: String?,
        params: Map<String, String> = emptyMap(),
    ) {
        tracker.track(
            eventName,
            analyticsParamsOf(PARAM_ANIME_ID to animeId, PARAM_ANIME_NAME to animeName) + params,
        )
    }

    private fun videoParams(video: AnimeVideo): Map<String, String> = analyticsParamsOf(
        PARAM_VIDEO_ID to video.id,
        PARAM_PLAYER to video.player,
        PARAM_PLAYER_ID to video.playerId,
        PARAM_DUBBING to video.dubbing,
        PARAM_EPISODE to video.episode,
    )

    private fun unsupportedPlayerParams(
        episode: String,
        playerName: String,
    ): Map<String, String> = analyticsParamsOf(
        PARAM_EPISODE to episode,
        PARAM_PLAYER to playerName,
    )

    internal companion object {
        private const val ERROR_COLLECTIONS_LOAD = "details_collections_load_error"
        private const val ERROR_DETAILS_LOAD = "details_load_error"
        private const val ERROR_RATING_LOAD = "details_rating_load_error"
        private const val ERROR_SUBSCRIPTIONS_LOAD = "details_subscriptions_load_error"

        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_COLLECTION_ID = "collection_id"
        private const val PARAM_DUBBING = "dubbing"
        private const val PARAM_EPISODE = "episode"
        private const val PARAM_FROM_AI = "from_ai"
        private const val PARAM_LIST = "list"
        private const val PARAM_PLAYER = "player"
        private const val PARAM_PLAYER_ID = "player_id"
        private const val PARAM_RATING = "rating"
        private const val PARAM_SELECTED_INDEX = "selected_index"
        private const val PARAM_TARGET_ANIME_ID = "target_anime_id"
        private const val PARAM_TARGET_ANIME_NAME = "target_anime_name"
        private const val PARAM_TARGET_STATE = "target_state"
        private const val PARAM_VIDEO_ID = "video_id"

        const val EVENT_DETAILS_SCREEN_OPENED = "details_screen"

        const val EVENT_DETAILS_RETRY = "details_retry"

        const val EVENT_DETAILS_WATCH_SELECTED = "details_watch_selected"

        const val EVENT_DETAILS_ANIME_SELECTED = "details_anime_selected"

        const val EVENT_DETAILS_BALANCER_CONFIRMED = "details_balancer_confirmed"

        const val EVENT_DETAILS_UNSUPPORTED_PLAYER_SHOWN = "details_unsupported_player_shown"

        const val EVENT_DETAILS_LIBRARY_LIST_SELECTED = "details_library_list_selected"

        const val EVENT_DETAILS_POSTER_CLICKED = "details_poster_clicked"

        const val EVENT_DETAILS_COMMENTS_SELECTED = "details_comments_selected"

        const val EVENT_DETAILS_SUBSCRIPTIONS_MOBILE_SELECTED =
            "details_subscriptions_mobile_selected"

        const val EVENT_DETAILS_SUBSCRIPTIONS_TV_SELECTED = "details_subscriptions_tv_selected"

        const val EVENT_DETAILS_SUBSCRIPTION_TV_TOGGLED = "details_subscription_tv_toggled"

        const val EVENT_COLLECTIONS_RETRY = "details_collections_retry"

        const val EVENT_COLLECTIONS_COLLECTION_SELECTED = "details_collections_collection_selected"

        const val EVENT_SUBSCRIPTIONS_RETRY = "details_subscriptions_retry"

        const val EVENT_SUBSCRIPTIONS_SUBSCRIPTION_TOGGLED =
            "details_subscriptions_subscription_toggled"

        const val EVENT_EPISODES_SCREEN_OPENED = "details_episodes_screen"

        const val EVENT_EPISODE_DUBBINGS_SCREEN_OPENED = "details_episode_dubbings_screen"

        const val EVENT_EPISODES_VIDEO_SELECTED = "details_episodes_video_selected"

        const val EVENT_EPISODES_BALANCER_CONFIRMED = "details_episodes_balancer_confirmed"

        const val EVENT_EPISODES_UNSUPPORTED_PLAYER_SHOWN =
            "details_episodes_unsupported_player_shown"

        const val EVENT_FULL_SCREEN_OPENED = "details_full_screen"

        const val EVENT_FULL_RETRY = "details_full_retry"

        const val EVENT_VIEWING_ORDER_SCREEN_OPENED = "details_viewing_order_screen"

        const val EVENT_VIEWING_ORDER_ANIME_SELECTED = "details_viewing_order_anime_selected"

        const val EVENT_SIMILAR_SCREEN_OPENED = "details_similar_screen"

        const val EVENT_SIMILAR_ANIME_SELECTED = "details_similar_anime_selected"

        const val EVENT_SIMILAR_SOURCE_SELECTED = "details_similar_source_selected"

        const val EVENT_SCREENSHOTS_SCREEN_OPENED = "details_screenshots_screen"

        const val EVENT_SCREENSHOTS_SCREENSHOT_SELECTED = "details_screenshots_screenshot_selected"

        const val EVENT_RATING_SCREEN_OPENED = "details_rating_screen"

        const val EVENT_RATING_RETRY = "details_rating_retry"

        const val EVENT_RATING_RATING_SELECTED = "details_rating_rating_selected"

        const val EVENT_RATING_RATING_DELETED = "details_rating_rating_deleted"

        const val EVENT_SUBSCRIPTIONS_SCREEN_OPENED = "details_subscriptions_screen"

        const val EVENT_TRAILERS_SCREEN_OPENED = "details_trailers_screen"

        const val EVENT_COLLECTIONS_SCREEN_OPENED = "details_collections_screen"
    }
}
