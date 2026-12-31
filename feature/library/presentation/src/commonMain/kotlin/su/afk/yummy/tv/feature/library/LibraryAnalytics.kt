package su.afk.yummy.tv.feature.library

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.model.LibraryRemoveTarget
import su.afk.yummy.tv.feature.library.model.LibraryTab

internal class LibraryAnalytics(private val tracker: AnalyticsTracker) {
    /**
     * Пользователь открыл экран библиотеки.
     */
    fun eventScreenOpened() {
        tracker.track(EVENT_SCREEN_OPENED)
    }

    /**
     * Пользователь выбрал аниме из библиотеки.
     *
     * Параметры: anime_id, anime_name, tab.
     */
    fun eventAnimeSelected(
        animeId: Int,
        tab: LibraryTab,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_ANIME_SELECTED,
            analyticsParamsOf(
                PARAM_ANIME_ID to animeId,
                PARAM_ANIME_NAME to animeName,
                PARAM_TAB to tab.analyticsValue(),
            ),
        )
    }

    /**
     * Пользователь продолжил просмотр из библиотеки.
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
     * Пользователь открыл детали из продолжения просмотра.
     *
     * Параметры: anime_id, anime_name, video_id.
     */
    fun eventContinueWatchingDetailsSelected(entry: HomeContinueWatchingItem) {
        tracker.track(
            EVENT_CONTINUE_WATCHING_DETAILS_SELECTED,
            analyticsParamsOf(
                PARAM_ANIME_ID to entry.animeId,
                PARAM_ANIME_NAME to entry.animeTitle,
                PARAM_VIDEO_ID to entry.videoId,
            ),
        )
    }

    /**
     * Пользователь выбрал вкладку библиотеки.
     *
     * Параметры: tab.
     */
    fun eventTabSelected(tab: LibraryTab) {
        tracker.track(EVENT_TAB_SELECTED, analyticsParamsOf(PARAM_TAB to tab.analyticsValue()))
    }

    /**
     * Пользователь сменил сортировку списков библиотеки.
     *
     * Параметры: sort, direction.
     */
    fun eventSortSelected(
        sort: LibrarySort,
        direction: LibrarySortDirection,
    ) {
        tracker.track(
            EVENT_SORT_SELECTED,
            analyticsParamsOf(
                PARAM_SORT to sort.analyticsValue(),
                PARAM_SORT_DIRECTION to direction.analyticsValue(),
            ),
        )
    }

    /**
     * Пользователь повторил загрузку удаленных списков библиотеки.
     */
    fun eventRetry() {
        tracker.track(EVENT_RETRY)
    }

    /**
     * Пользователь удалил прогресс просмотра.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRemoveWatchProgress(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_REMOVE_WATCH_PROGRESS,
            analyticsParamsOf(
                PARAM_ANIME_ID to animeId,
                PARAM_ANIME_NAME to animeName,
            ),
        )
    }

    /**
     * Пользователь удалил запись из библиотеки.
     *
     * Параметры: anime_id, anime_name, tab, target, remote, list.
     */
    fun eventRemoveEntry(
        animeId: Int,
        tab: LibraryTab,
        target: LibraryRemoveTarget,
        remote: Boolean,
        list: UserAnimeList?,
        animeName: String?,
    ) {
        tracker.track(
            EVENT_REMOVE_ENTRY,
            analyticsParamsOf(
                PARAM_ANIME_ID to animeId,
                PARAM_TAB to tab.analyticsValue(),
                PARAM_ANIME_NAME to animeName,
                PARAM_TARGET to target.analyticsValue(),
                PARAM_REMOTE to remote,
                PARAM_LIST to list?.name?.lowercase(),
            ),
        )
    }

    /**
     * Удаленные списки библиотеки не загрузились.
     */
    fun eventLoadError(error: Throwable) {
        tracker.reportError(
            groupIdentifier = EVENT_LOAD_ERROR,
            message = "$LOAD_ERROR_MESSAGE_PREFIX: ${error.analyticsType()}",
            throwable = error,
        )
    }

    /**
     * Сетевое удаление записи из библиотеки не выполнилось.
     */
    fun eventRemoveError(
        target: LibraryRemoveTarget,
        error: Throwable,
    ) {
        tracker.reportError(
            groupIdentifier = EVENT_REMOVE_ERROR,
            message = "$REMOVE_ERROR_MESSAGE_PREFIX " +
                "(target=${target.analyticsValue()}): ${error.analyticsType()}",
            throwable = error,
        )
    }

    private fun LibraryTab.analyticsValue(): String = name.lowercase()

    private fun LibraryRemoveTarget.analyticsValue(): String = name.lowercase()

    private fun LibrarySort.analyticsValue(): String = name.lowercase()

    private fun LibrarySortDirection.analyticsValue(): String = name.lowercase()

    internal companion object {
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_LIST = "list"
        private const val PARAM_REMOTE = "remote"
        private const val PARAM_SORT = "sort"
        private const val PARAM_SORT_DIRECTION = "direction"
        private const val PARAM_TAB = "tab"
        private const val PARAM_TARGET = "target"
        private const val PARAM_VIDEO_ID = "video_id"
        private const val LOAD_ERROR_MESSAGE_PREFIX = "Library load failed"
        private const val REMOVE_ERROR_MESSAGE_PREFIX = "Library remove failed"

        const val EVENT_SCREEN_OPENED = "library_screen"
        const val EVENT_ANIME_SELECTED = "library_anime_selected"
        const val EVENT_CONTINUE_WATCHING_SELECTED = "library_continue_watching_selected"
        const val EVENT_CONTINUE_WATCHING_DETAILS_SELECTED =
            "library_continue_watching_details_selected"
        const val EVENT_TAB_SELECTED = "library_tab_selected"
        const val EVENT_SORT_SELECTED = "library_sort_selected"
        const val EVENT_RETRY = "library_retry"
        const val EVENT_REMOVE_ENTRY = "library_remove_entry"
        const val EVENT_REMOVE_WATCH_PROGRESS = "library_remove_watch_progress"
        const val EVENT_LOAD_ERROR = "library_load_error"
        const val EVENT_REMOVE_ERROR = "library_remove_error"
    }
}
