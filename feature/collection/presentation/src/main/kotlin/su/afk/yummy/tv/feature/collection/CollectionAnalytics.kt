package su.afk.yummy.tv.feature.collection

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import javax.inject.Inject

internal class CollectionAnalytics @Inject constructor(
    private val tracker: AnalyticsTracker,
) {
    /**
     * Пользователь открыл экран коллекции.
     *
     * Параметры: collection_id.
     */
    fun eventScreenOpened(collectionId: Int) {
        tracker.track(
            EVENT_SCREEN_OPENED,
            analyticsParamsOf(PARAM_COLLECTION_ID to collectionId),
        )
    }

    /**
     * Пользователь повторил загрузку коллекции.
     *
     * Параметры: collection_id.
     */
    fun eventRetry(collectionId: Int) {
        tracker.track(EVENT_RETRY, analyticsParamsOf(PARAM_COLLECTION_ID to collectionId))
    }

    /**
     * Ошибка загрузки коллекции.
     */
    fun eventLoadError(throwable: Throwable) {
        tracker.reportError(
            groupIdentifier = EVENT_LOAD_ERROR,
            message = "CollectionViewModel: ${throwable.analyticsType()}",
            throwable = throwable,
        )
    }

    /**
     * Пользователь выбрал аниме из коллекции.
     *
     * Параметры: collection_id, anime_id, anime_name.
     */
    fun eventAnimeSelected(collectionId: Int, animeId: Int, animeName: String? = null) {
        tracker.track(
            EVENT_ANIME_SELECTED,
            analyticsParamsOf(
                PARAM_COLLECTION_ID to collectionId,
                PARAM_ANIME_ID to animeId,
                PARAM_ANIME_NAME to animeName,
            ),
        )
    }


    internal companion object {
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_COLLECTION_ID = "collection_id"

        const val EVENT_SCREEN_OPENED = "collection_screen"
        const val EVENT_RETRY = "collection_retry"
        const val EVENT_LOAD_ERROR = "collection_load_error"
        const val EVENT_ANIME_SELECTED = "collection_anime_selected"
    }
}
