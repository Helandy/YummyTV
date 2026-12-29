package su.afk.yummy.tv.domain.library.model

/** Сводка локальных гостевых данных (`ownerId = 0`), доступных для переноса в аккаунт. */
data class GuestLibraryTransferSummary(
    val libraryCount: Int = 0,
    val continueWatchingCount: Int = 0,
    val watchLaterCount: Int = 0,
) {
    val hasAnyData: Boolean
        get() = libraryCount > 0 || continueWatchingCount > 0 || watchLaterCount > 0
}
