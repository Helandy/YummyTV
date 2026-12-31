package su.afk.yummy.tv.di.feature.comments.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.comments.di.CommentsDataModule
import su.afk.yummy.tv.data.comments.network.YaniCommentsApi
import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

val featureCommentsDataModule = module {
    single<YaniCommentsApi> { CommentsDataModule.provideYaniCommentsApi(clientProvider = get()) }
    single<CommentsRepository> {
        CommentsDataModule.provideCommentsRepository(
            api = get(),
            commentsStorage = get(),
            settingsStore = get(),
        )
    }
}
