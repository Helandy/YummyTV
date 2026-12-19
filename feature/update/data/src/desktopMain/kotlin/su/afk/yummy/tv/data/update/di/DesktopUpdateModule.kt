package su.afk.yummy.tv.data.update.di

import kotlinx.serialization.json.Json
import org.koin.dsl.module
import su.afk.yummy.tv.data.update.network.GitHubReleaseParser
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.data.update.repository.GitHubUpdateRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase

val desktopUpdateModule = module {
    single<UpdateRepository> {
        val source = GitHubReleaseSource(get(), GitHubReleaseParser(), Json { ignoreUnknownKeys = true })
        GitHubUpdateRepository(source, get())
    }
    factory { GetAppReleaseHistoryUseCase(get()) }
}
