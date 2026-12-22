package su.afk.yummy.tv.core.storage.outbox.di

import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.outbox.OutboxPendingMutationQueue
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.outbox.PendingMutationStore
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler

object PendingMutationStorageModule {

    internal fun providePendingMutationStore(db: AppDatabase, settings: YaniAccountSettingsStore): PendingMutationStore =
        PendingMutationStore(db.pendingMutationDao(), settings.yaniUserId)

    internal fun providePendingMutationOutbox(
        store: PendingMutationStore,
    ): PendingMutationOutbox = store

    internal fun providePendingMutationQueue(
        outbox: PendingMutationOutbox,
        scheduler: PendingMutationSyncScheduler,
    ): PendingMutationQueue = OutboxPendingMutationQueue(outbox, scheduler)
}
