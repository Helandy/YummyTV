package su.afk.yummy.tv.core.storage.comments.di

import su.afk.yummy.tv.core.storage.comments.CommentsStorage
import su.afk.yummy.tv.core.storage.comments.CommentsStorageStore
import su.afk.yummy.tv.core.storage.db.AppDatabase

object CommentsStorageModule {

    internal fun provideCommentsStorageStore(db: AppDatabase): CommentsStorageStore =
        CommentsStorageStore(db.commentsStorageDao())

    internal fun provideCommentsStorage(store: CommentsStorageStore): CommentsStorage = store
}
