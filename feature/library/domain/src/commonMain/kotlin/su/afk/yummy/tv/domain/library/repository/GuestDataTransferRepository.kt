package su.afk.yummy.tv.domain.library.repository

import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferSummary

/** Доступ к гостевым данным прогресса и «Посмотреть позже» для переноса в аккаунт. */
interface GuestDataTransferRepository {

    suspend fun getLocalGuestCounts(): GuestLibraryTransferSummary

    /** Копирует отсутствующие у [targetUserId] записи прогресса из гостевой базы, не удаляя исходные. */
    suspend fun copyMissingWatchProgressFromGuest(targetUserId: Int): Int

    /** Копирует отсутствующие у [targetUserId] записи «Посмотреть позже» из гостевой базы, не удаляя исходные. */
    suspend fun copyMissingWatchLaterFromGuest(targetUserId: Int): Int
}
