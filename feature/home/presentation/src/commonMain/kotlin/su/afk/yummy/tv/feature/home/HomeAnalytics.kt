package su.afk.yummy.tv.feature.home

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem

internal class HomeAnalytics(private val tracker: AnalyticsTracker) {
    /**
     * Пользователь открыл главный экран.
     */
    fun eventScreenOpened() {
        tracker.track(EVENT_SCREEN_OPENED)
    }

    /**
     * Пользователь выбрал аниме на главном экране.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventAnimeSelected(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_ANIME_SELECTED, analyticsParamsOf(PARAM_ANIME_ID to animeId, PARAM_ANIME_NAME to animeName))
    }

    /**
     * Пользователь выбрал коллекцию на главном экране.
     *
     * Параметры: collection_id.
     */
    fun eventCollectionSelected(collectionId: Int) {
        tracker.track(
            EVENT_COLLECTION_SELECTED,
            analyticsParamsOf(PARAM_COLLECTION_ID to collectionId),
        )
    }

    /**
     * Пользователь продолжил просмотр с главного экрана.
     *
     * Параметры: anime_id, anime_name, video_id.
     */
    fun eventContinueWatchingSelected(entry: HomeContinueWatchingItem) {
        tracker.track(
            EVENT_CONTINUE_WATCHING_SELECTED,
            analyticsParamsOf(
                PARAM_ANIME_ID to entry.animeId,
                PARAM_ANIME_NAME to entry.animeTitle,
                PARAM_VIDEO_ID to entry.videoId,
            ),
        )
    }

    /**
     * Пользователь скрыл тайтл из блока рекомендаций.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRecommendationHidden(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_RECOMMENDATION_HIDDEN,
            analyticsParamsOf(PARAM_ANIME_ID to animeId, PARAM_ANIME_NAME to animeName),
        )
    }

    /**
     * Пользователь вернул тайтл в блок рекомендаций.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRecommendationRestored(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_RECOMMENDATION_RESTORED,
            analyticsParamsOf(PARAM_ANIME_ID to animeId, PARAM_ANIME_NAME to animeName),
        )
    }

    /**
     * Пользователь повторил загрузку главного экрана.
     */
    fun eventRetry() {
        tracker.track(EVENT_RETRY)
    }

    /**
     * Главный экран не загрузился.
     */
    fun eventLoadError(error: Throwable) {
        tracker.reportError(
            groupIdentifier = EVENT_LOAD_ERROR,
            message = "$ERROR_MESSAGE_PREFIX: ${error.analyticsType()}",
            throwable = error,
        )
    }

    internal companion object {
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_COLLECTION_ID = "collection_id"
        private const val PARAM_VIDEO_ID = "video_id"
        private const val ERROR_MESSAGE_PREFIX = "Home feed load failed"

        const val EVENT_SCREEN_OPENED = "home_screen"
        const val EVENT_ANIME_SELECTED = "home_anime_selected"
        const val EVENT_COLLECTION_SELECTED = "home_collection_selected"
        const val EVENT_CONTINUE_WATCHING_SELECTED = "home_continue_watching_selected"
        const val EVENT_RECOMMENDATION_HIDDEN = "home_recommendation_hidden"
        const val EVENT_RECOMMENDATION_RESTORED = "home_recommendation_restored"
        const val EVENT_RETRY = "home_retry"
        const val EVENT_LOAD_ERROR = "home_load_error"
    }
}
