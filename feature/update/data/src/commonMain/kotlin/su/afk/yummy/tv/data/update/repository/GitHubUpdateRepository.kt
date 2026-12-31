package su.afk.yummy.tv.data.update.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.data.update.mapper.domainVersion
import su.afk.yummy.tv.data.update.mapper.toDomain
import su.afk.yummy.tv.data.update.mapper.toReleaseNotes
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.model.ReleasesUnavailableException
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.update.utils.PRERELEASE_VERSION_SUFFIX
import su.afk.yummy.tv.domain.update.utils.compareVersions
import su.afk.yummy.tv.domain.update.utils.isVersionNewer

internal class GitHubUpdateRepository(
    private val source: GitHubReleaseSource,
    private val featureToggleProvider: FeatureToggleProvider,
) : UpdateRepository {

    // Общий бюджет на GitHub оставляет время для обновления из флагов.
    override suspend fun latestRelease(
        currentVersion: String,
        includePrerelease: Boolean,
    ): AppRelease? {
        val github = withTimeoutOrNull(GITHUB_TIMEOUT_MS) {
            var missingApkTag: String? = null
            if (!includePrerelease) {
                val stable = githubOrNull { source.latest() }?.takeUnless { it.prerelease || it.draft }
                if (stable != null) {
                    val release = githubOrNull {
                        val result = stable.withApk()
                        if (result == null) missingApkTag = stable.tagName
                        result
                    }
                    if (release != null) {
                        val count = if (isVersionNewer(currentVersion, release.version)) 1 else 0
                        return@withTimeoutOrNull release.copy(updatesCount = count)
                    }
                }
            }
            githubOrNull { latestFromList(currentVersion, includePrerelease, missingApkTag) }
        }
        val fromFlags = fallbackRelease(currentVersion, includePrerelease)
        return pickNewer(github, fromFlags)
    }

    // Проверяем вложения по убыванию версии до первого доступного APK.
    private suspend fun latestFromList(
        currentVersion: String,
        includePrerelease: Boolean,
        skippedTag: String?,
    ): AppRelease? {
        val candidates = source.page(1).releases
            .filter { !it.draft && it.tagName != skippedTag && (includePrerelease || !it.prerelease) }
            .sortedWith { a, b -> compareVersions(b.domainVersion(), a.domainVersion()) }
        for ((index, candidate) in candidates.withIndex()) {
            val release = candidate.withApk() ?: continue
            val count = candidates.drop(index).count { isVersionNewer(currentVersion, it.domainVersion()) }
            return release.copy(updatesCount = count)
        }
        return null
    }

    private suspend fun GitHubReleaseDto.withApk(): AppRelease? {
        if (!needsAssetLookup) return toDomain()
        val apk = source.apk(tagName) ?: return null
        return copy(assets = listOf(apk)).toDomain()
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

    private suspend fun <T> githubOrNull(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun fallbackRelease(
        currentVersion: String,
        includePrerelease: Boolean,
    ): AppRelease? {
        val stable = readFlagRelease(
            urlFlag = FeatureFlags.updateFallbackApkUrl,
            versionFlag = FeatureFlags.updateFallbackVersion,
            changelogFlag = FeatureFlags.updateFallbackChangelog,
            currentVersion = currentVersion,
            isPrerelease = false,
        )
        val beta = if (includePrerelease) {
            readFlagRelease(
                urlFlag = FeatureFlags.updateFallbackBetaApkUrl,
                versionFlag = FeatureFlags.updateFallbackBetaVersion,
                changelogFlag = FeatureFlags.updateFallbackBetaChangelog,
                currentVersion = currentVersion,
                isPrerelease = true,
            )
        } else {
            null
        }
        return pickNewer(stable, beta)
    }

    private fun readFlagRelease(
        urlFlag: FeatureFlag.StringFlag,
        versionFlag: FeatureFlag.StringFlag,
        changelogFlag: FeatureFlag.StringFlag,
        currentVersion: String,
        isPrerelease: Boolean,
    ): AppRelease? {
        val url = featureToggleProvider.getString(urlFlag).trim()
        val rawVersion = featureToggleProvider.getString(versionFlag).trim()
        if (!url.startsWith("https://", ignoreCase = true) || rawVersion.isBlank()) return null
        val version = if (isPrerelease && '-' !in rawVersion) rawVersion + PRERELEASE_VERSION_SUFFIX else rawVersion
        return AppRelease(
            version = version,
            changelog = featureToggleProvider.getString(changelogFlag).trim(),
            apkUrl = url,
            isPrerelease = isPrerelease,
            updatesCount = if (isVersionNewer(currentVersion, version)) 1 else 0,
        )
    }

    private fun pickNewer(
        primary: AppRelease?,
        candidate: AppRelease?,
    ): AppRelease? = when {
        primary == null -> candidate
        candidate == null -> primary
        compareVersions(candidate.version, primary.version) > 0 -> candidate
        else -> primary
    }

    private companion object {
        const val GITHUB_TIMEOUT_MS = 10_000L
    }
}
