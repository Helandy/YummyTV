package su.afk.yummy.tv.data.comments.di

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.comments.CommentsStorage
import su.afk.yummy.tv.data.comments.network.YaniCommentsApi
import su.afk.yummy.tv.data.comments.repository.YaniCommentsRepository
import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

object CommentsDataModule {

    fun provideYaniCommentsApi(clientProvider: YaniClientProvider): YaniCommentsApi =
        YaniCommentsApi(clientProvider::get, YANI_BASE_URL)

    fun provideCommentsRepository(
        api: YaniCommentsApi,
        commentsStorage: CommentsStorage,
        settingsStore: YaniAccountSettingsStore,
    ): CommentsRepository =
        YaniCommentsRepository(
            api = api,
            commentsStorage = commentsStorage,
            userId = { settingsStore.yaniUserId.first() },
            languageCode = settingsStore::currentLanguageCode,
            dispatcher = Dispatchers.IO,
        )
}
