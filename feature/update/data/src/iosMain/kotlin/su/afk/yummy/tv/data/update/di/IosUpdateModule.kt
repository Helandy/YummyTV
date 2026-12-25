package su.afk.yummy.tv.data.update.di

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import su.afk.yummy.tv.data.update.UpdateConfig
import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.data.update.dto.GitHubReleasePage
import su.afk.yummy.tv.data.update.mapper.domainVersion
import su.afk.yummy.tv.data.update.mapper.toReleaseNotes
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.data.update.network.ReleaseHtmlParser
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.model.ReleasesUnavailableException
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.UpdateDownloadRepository
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.update.utils.compareVersions
import su.afk.yummy.tv.domain.update.utils.isVersionNewer

private object IosNoOpReleaseHtmlParser : ReleaseHtmlParser {
    override fun latest(html: String): GitHubReleaseDto = error("HTML release fallback is not supported on iOS")
    override fun page(html: String): GitHubReleasePage = GitHubReleasePage(emptyList(), hasNext = false)
    override fun apk(html: String, tag: String): GitHubReleaseDto.Asset? = null
}

private class IosGitHubUpdateRepository(
    private val source: GitHubReleaseSource,
) : UpdateRepository {

    override suspend fun latestRelease(currentVersion: String, includePrerelease: Boolean): AppRelease? =
        withTimeoutOrNull(GITHUB_TIMEOUT_MS) {
            if (!includePrerelease) {
                val stable = githubOrNull { source.latest() }?.takeUnless { it.prerelease || it.draft }
                if (stable != null) {
                    val release = stable.toIosRelease()
                    if (release != null) {
                        val count = if (isVersionNewer(currentVersion, release.version)) 1 else 0
                        return@withTimeoutOrNull release.copy(updatesCount = count)
                    }
                }
            }
            githubOrNull {
                val candidates = source.page(1).releases
                    .filter { !it.draft && (includePrerelease || !it.prerelease) }
                    .sortedWith { a, b -> compareVersions(b.domainVersion(), a.domainVersion()) }
                val top = candidates.firstOrNull() ?: return@githubOrNull null
                val release = top.toIosRelease() ?: return@githubOrNull null
                val count = candidates.count { isVersionNewer(currentVersion, it.domainVersion()) }
                release.copy(updatesCount = count)
            }
        }

    override suspend fun releaseHistory(
        currentVersion: String,
        includePrerelease: Boolean,
        page: Int,
    ): AppReleaseHistoryPage = try {
        val result = source.page(page)
        val items = result.releases
            .mapNotNull { it.toReleaseNotes() }
            .filter { (includePrerelease || !it.isPrerelease) && !isVersionNewer(currentVersion, it.version) }
            .sortedWith { a, b -> compareVersions(b.version, a.version) }
        AppReleaseHistoryPage(items, result.hasNext)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ReleasesUnavailableException(e)
    }

    private fun GitHubReleaseDto.toIosRelease(): AppRelease? {
        if (draft) return null
        val ipaUrl = assets.firstOrNull { it.browserDownloadUrl.endsWith(".ipa", ignoreCase = true) }
            ?.browserDownloadUrl
        val releaseUrl = ipaUrl
            ?: "${UpdateConfig.ORIGIN}/${UpdateConfig.GITHUB_OWNER}/${UpdateConfig.GITHUB_REPO}/releases/tag/$tagName"
        return AppRelease(
            version = domainVersion(),
            changelog = body.orEmpty(),
            apkUrl = releaseUrl,
            isPrerelease = prerelease,
        )
    }

    private suspend fun <T> githubOrNull(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val GITHUB_TIMEOUT_MS = 10_000L
    }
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
    single { GitHubReleaseSource(get(), IosNoOpReleaseHtmlParser, Json { ignoreUnknownKeys = true }) }
    single<UpdateRepository> { IosGitHubUpdateRepository(get()) }
    single<UpdatePrefetchRepository> { IosNoOpUpdatePrefetchRepository }
    single<UpdateDownloadRepository> { IosNoOpUpdateDownloadRepository }
}
