package su.afk.yummy.tv.data.update.service

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.data.update.R
import su.afk.yummy.tv.data.update.apk.PrefetchedApk
import su.afk.yummy.tv.data.update.utils.matchesReleaseVersion
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.ApkDownloadRepository
import java.io.File
import kotlin.math.roundToInt

/** Скачивает APK и публикует прогресс и итог в [UpdateDownloadStateHolder]; общий для сервиса и запасного пути. */

internal class UpdateDownloadRunner(
    private val context: Context,
    private val apkDownloadRepository: ApkDownloadRepository,
    private val cache: PrefetchedApk,
    private val stateHolder: UpdateDownloadStateHolder,
    private val featureToggleProvider: FeatureToggleProvider,
) {
    private val lock = Mutex()

    /** [onPercent] вызывается при изменении целого процента прогресса. Возвращает итоговое состояние. */
    suspend fun run(
        url: String,
        prefetchVersion: String? = null,
        onPercent: (Int) -> Unit = {},
    ): UpdateDownloadState = lock.withLock {
        val existing = stateHolder.current(url) as? UpdateDownloadState.Downloaded
        if (existing != null && java.io.File(existing.path).isFile) return@withLock existing
        if (prefetchVersion != null && (cache.url != url || cache.version != prefetchVersion)) {
            return@withLock UpdateDownloadState.Idle
        }
        stateHolder.update(url, UpdateDownloadState.Downloading(progress = 0f))
        val result = try {
            val file = try {
                download(url, url, onPercent)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Основная ссылка не скачалась — резервная прямая ссылка; состояние остаётся под ключом [url].
                val fallback = fallbackUrl(url, prefetchVersion) ?: throw e
                stateHolder.update(url, UpdateDownloadState.Downloading(progress = 0f))
                download(fallback, url, onPercent)
            }
            val ready = if (prefetchVersion == null) file else cache.save(file, url, prefetchVersion)
            UpdateDownloadState.Downloaded(ready.absolutePath)
        } catch (e: CancellationException) {
            stateHolder.update(url, UpdateDownloadState.Idle)
            throw e
        } catch (e: Exception) {
            UpdateDownloadState.Failed(e.message ?: context.getString(R.string.update_download_error_unknown))
        }
        stateHolder.update(url, result)
        result
    }

    private suspend fun download(
        source: String,
        stateKey: String,
        onPercent: (Int) -> Unit,
    ): File {
        var lastPercent = -1
        return apkDownloadRepository.download(source) { progress ->
            val percent = (progress * PERCENT_MAX).roundToInt()
            if (percent == lastPercent) return@download
            lastPercent = percent
            currentCoroutineContext().ensureActive()
            stateHolder.update(stateKey, UpdateDownloadState.Downloading(progress))
            onPercent(percent)
        }.let(::File)
    }

    private fun fallbackUrl(
        primary: String,
        targetVersion: String?,
    ): String? {
        if (targetVersion != null) {
            val betaVersion = featureToggleProvider.getString(FeatureFlags.updateFallbackBetaVersion).trim()
            if (betaVersion.isNotEmpty() && matchesReleaseVersion(betaVersion, targetVersion)) {
                return featureToggleProvider.getString(FeatureFlags.updateFallbackBetaApkUrl).trim()
                    .takeIf { it.startsWith("https://", ignoreCase = true) && it != primary }
            }
            val stableVersion = featureToggleProvider.getString(FeatureFlags.updateFallbackVersion).trim()
            if (stableVersion.isNotEmpty() && !matchesReleaseVersion(stableVersion, targetVersion)) {
                return null
            }
        }
        return featureToggleProvider.getString(FeatureFlags.updateFallbackApkUrl).trim()
            .takeIf { it.startsWith("https://", ignoreCase = true) && it != primary }
    }

    private companion object {
        const val PERCENT_MAX = 100
    }
}
