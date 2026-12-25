package su.afk.yummy.tv.data.update.di

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.dsl.module
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.UpdateDownloadRepository
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository

private object IosNoOpUpdateRepository : UpdateRepository {
    override suspend fun latestRelease(currentVersion: String, includePrerelease: Boolean): AppRelease? = null
    override suspend fun releaseHistory(
        currentVersion: String,
        includePrerelease: Boolean,
        page: Int,
    ): AppReleaseHistoryPage = AppReleaseHistoryPage(items = emptyList(), hasNext = false)
}

private object IosNoOpUpdatePrefetchRepository : UpdatePrefetchRepository {
    override suspend fun cachedRelease(): AppRelease? = null
    override suspend fun prepare(release: AppRelease, automatic: Boolean): Boolean = false
    override suspend fun clear() = Unit
}

private object IosNoOpUpdateDownloadRepository : UpdateDownloadRepository {
    override fun start(url: String) = Unit
    override fun observe(url: String): Flow<UpdateDownloadState> = flowOf(UpdateDownloadState.Idle)
}

val iosUpdateModule = module {
    single<UpdateRepository> { IosNoOpUpdateRepository }
    single<UpdatePrefetchRepository> { IosNoOpUpdatePrefetchRepository }
    single<UpdateDownloadRepository> { IosNoOpUpdateDownloadRepository }
}
