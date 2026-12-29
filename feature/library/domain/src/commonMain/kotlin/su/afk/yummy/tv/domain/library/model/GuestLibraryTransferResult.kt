package su.afk.yummy.tv.domain.library.model

/** Результат дополняющего переноса локальных гостевых данных в авторизованный аккаунт. */
data class GuestLibraryTransferResult(
    val transferredLibraryCount: Int = 0,
    val skippedLibraryCount: Int = 0,
    val failedLibraryCount: Int = 0,
    val transferredWatchProgressCount: Int = 0,
    val transferredWatchLaterCount: Int = 0,
) {
    val hasFailures: Boolean
        get() = failedLibraryCount > 0
}
