package su.afk.yummy.tv.feature.catalog

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import su.afk.yummy.tv.domain.catalog.model.SearchFilters

internal class CatalogAnalytics(private val tracker: AnalyticsTracker) {
    /**
     * Пользователь открыл экран поиска.
     */
    fun eventScreenOpened() {
        tracker.track(EVENT_SCREEN_OPENED)
    }

    /**
     * Пользователь выбрал аниме из результатов поиска.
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
     * Пользователь открыл панель фильтров поиска.
     */
    fun eventFiltersOpened() {
        tracker.track(EVENT_FILTERS_OPENED)
    }

    /**
     * Пользователь закрыл панель фильтров поиска без применения.
     */
    fun eventFiltersClosed() {
        tracker.track(EVENT_FILTERS_CLOSED)
    }

    /**
     * Пользователь повторил загрузку поиска.
     */
    fun eventRetry() {
        tracker.track(EVENT_RETRY)
    }

    fun eventRandomAnimeRequested() {
        tracker.track(EVENT_RANDOM_ANIME_REQUESTED)
    }

    fun eventRandomAnimeOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_RANDOM_ANIME_OPENED,
            analyticsParamsOf(PARAM_ANIME_ID to animeId, PARAM_ANIME_NAME to animeName),
        )
    }

    fun eventRandomAnimeLoadError(error: Throwable) {
        tracker.reportError(
            groupIdentifier = EVENT_RANDOM_ANIME_LOAD_ERROR,
            message = "Random anime load failed: ${error.analyticsType()}",
            throwable = error,
        )
    }

    /**
     * Результаты поиска не загрузились.
     */
    fun eventLoadError(
        query: String,
        filters: SearchFilters,
        offset: Int,
        error: Throwable,
    ) {
        tracker.reportError(
            groupIdentifier = EVENT_LOAD_ERROR,
            message = "$ERROR_MESSAGE_PREFIX " +
                "(has_query=${query.isNotBlank()}, " +
                "filters=${filters.activeCount}, " +
                "offset=$offset): ${error.analyticsType()}",
            throwable = error,
        )
    }

    /**
     * Пользователь явно отправил поисковый запрос из внешнего ввода.
     *
     * Параметры: has_query, filter_count, source.
     */
    fun eventExternalSearchSubmitted() {
        eventSearchSubmitted(
            hasQuery = true,
            filterCount = 0,
            source = SOURCE_EXTERNAL,
        )
    }

    /**
     * Пользователь явно отправил поисковый запрос из экрана поиска.
     *
     * Параметры: has_query, filter_count, source.
     */
    fun eventManualSearchSubmitted(
        hasQuery: Boolean,
        filterCount: Int,
    ) {
        eventSearchSubmitted(
            hasQuery = hasQuery,
            filterCount = filterCount,
            source = SOURCE_MANUAL,
        )
    }

    private fun eventSearchSubmitted(
        hasQuery: Boolean,
        filterCount: Int,
        source: String,
    ) {
        tracker.track(
            EVENT_SEARCH_SUBMIT,
            analyticsParamsOf(
                PARAM_HAS_QUERY to hasQuery,
                PARAM_FILTER_COUNT to filterCount,
                PARAM_SOURCE to source,
            ),
        )
    }

    /**
     * Пользователь применил фильтры поиска.
     *
     * Параметры: screen, action, has_query, filter_count.
     */
    fun eventFiltersApplied(
        hasQuery: Boolean,
        filterCount: Int,
    ) {
        eventFiltersApply(ACTION_APPLY, hasQuery, filterCount)
    }

    /**
     * Пользователь сбросил фильтры поиска.
     *
     * Параметры: screen, action, has_query, filter_count.
     */
    fun eventFiltersReset(
        hasQuery: Boolean,
        filterCount: Int,
    ) {
        eventFiltersApply(ACTION_RESET, hasQuery, filterCount)
    }

    private fun eventFiltersApply(
        action: String,
        hasQuery: Boolean,
        filterCount: Int,
    ) {
        tracker.track(
            EVENT_SEARCH_FILTERS_APPLY,
            analyticsParamsOf(
                PARAM_SCREEN to SCREEN_SEARCH,
                PARAM_ACTION to action,
                PARAM_HAS_QUERY to hasQuery,
                PARAM_FILTER_COUNT to filterCount,
            ),
        )
    }

    internal companion object {
        private const val ACTION_APPLY = "apply"
        private const val ACTION_RESET = "reset"
        private const val PARAM_ACTION = "action"
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_FILTER_COUNT = "filter_count"
        private const val PARAM_HAS_QUERY = "has_query"
        private const val PARAM_SCREEN = "screen"
        private const val PARAM_SOURCE = "source"
        private const val SCREEN_SEARCH = "search"
        private const val SOURCE_EXTERNAL = "external"
        private const val SOURCE_MANUAL = "manual"
        private const val ERROR_MESSAGE_PREFIX = "Search load failed"

        const val EVENT_SCREEN_OPENED = "search_screen"
        const val EVENT_ANIME_SELECTED = "search_anime_selected"
        const val EVENT_FILTERS_OPENED = "search_filters_opened"
        const val EVENT_FILTERS_CLOSED = "search_filters_closed"
        const val EVENT_RETRY = "search_retry"
        const val EVENT_LOAD_ERROR = "search_load_error"
        const val EVENT_RANDOM_ANIME_REQUESTED = "search_random_anime_requested"
        const val EVENT_RANDOM_ANIME_OPENED = "search_random_anime_opened"
        const val EVENT_RANDOM_ANIME_LOAD_ERROR = "search_random_anime_load_error"
        const val EVENT_SEARCH_SUBMIT = "search_submit"
        const val EVENT_SEARCH_FILTERS_APPLY = "search_filters_apply"
    }
}
