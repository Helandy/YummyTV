package su.afk.yummy.tv.data.update.di

import su.afk.yummy.tv.data.update.repository.DesktopGitHubReleases
import su.afk.yummy.tv.domain.update.repository.DesktopReleaseRepository

import kotlinx.serialization.json.Json
import org.koin.dsl.module
import su.afk.yummy.tv.data.update.network.GitHubReleaseParser
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.data.update.repository.GitHubUpdateRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository

val desktopUpdateModule = module {
    single { GitHubReleaseSource(get(), GitHubReleaseParser(), Json { ignoreUnknownKeys = true }) }
    single<DesktopReleaseRepository> { DesktopGitHubReleases(get()) }
    single<UpdateRepository> {
        GitHubUpdateRepository(get(), get())
    }
}
