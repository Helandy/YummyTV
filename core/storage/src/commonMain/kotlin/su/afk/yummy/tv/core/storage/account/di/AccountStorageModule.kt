package su.afk.yummy.tv.core.storage.account.di

import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountStorageStore
import su.afk.yummy.tv.core.storage.db.AppDatabase

object AccountStorageModule {

    internal fun provideAccountStorageStore(db: AppDatabase): AccountStorageStore =
        AccountStorageStore(
            db = db,
            profileDao = db.accountProfileDao(),
            userListsDao = db.accountUserListsDao(),
            animeRatingsDao = db.accountAnimeRatingsDao(),
            collectionsDao = db.accountCollectionsDao(),
            videoSubscriptionsDao = db.accountVideoSubscriptionsDao(),
            notificationsDao = db.accountNotificationsDao(),
            userProfileDao = db.accountUserProfileDao(),
        )

    internal fun provideAccountStorage(store: AccountStorageStore): AccountStorage = store
}
