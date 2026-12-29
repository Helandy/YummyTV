package su.afk.yummy.tv.core.storage.guest

/** Количество локальных записей гостя (`ownerId = 0`) вне таблицы `library`. */
data class GuestLocalDataCounts(
    val continueWatchingCount: Int = 0,
    val watchLaterCount: Int = 0,
)
