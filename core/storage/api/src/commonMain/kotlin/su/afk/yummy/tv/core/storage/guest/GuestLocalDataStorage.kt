package su.afk.yummy.tv.core.storage.guest

/**
 * Доступ к гостевым локальным данным (`ownerId = 0`) для их дополняющего копирования в аккаунт.
 * Исходные записи гостя при копировании не изменяются и не удаляются.
 */
interface GuestLocalDataStorage {

    suspend fun getGuestCounts(): GuestLocalDataCounts

    /** Копирует отсутствующие у [targetOwnerId] записи прогресса и suppressions. Возвращает число добавленных строк. */
    suspend fun copyMissingWatchProgressFromGuest(targetOwnerId: Int): Int

    /** Копирует отсутствующие у [targetOwnerId] записи «Посмотреть позже». Возвращает число добавленных строк. */
    suspend fun copyMissingWatchLaterFromGuest(targetOwnerId: Int): Int

    /** Возвращает `true`, если в гостевой базе (`ownerId = 0`) есть хотя бы одна запись. */
    suspend fun hasGuestData(): Boolean

    /** Удаляет все локальные данные гостя (`ownerId = 0`): списки/избранное, прогресс и «Посмотреть позже». */
    suspend fun clearGuestData()
}
