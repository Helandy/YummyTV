package su.afk.yummy.tv.feature.settings.ui.desktop.utils

import androidx.compose.runtime.getValue
import coil3.PlatformContext
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentIndexerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentSettings

internal suspend fun cacheSize(context: PlatformContext): String {
    val loader = SingletonImageLoader.get(context)
    return withContext(Dispatchers.IO) {
        val disk = loader.diskCache?.size ?: 0L
        val ram = loader.memoryCache?.size ?: 0L
        "RAM ${ram / 1024} KiB · SSD ${disk / 1024} KiB"
    }
}

internal suspend fun clearCaches(
    context: PlatformContext,
    diagnostics: DesktopSettingsDiagnostics,
) {
    val loader = SingletonImageLoader.get(context)
    diagnostics.purgeStorageCaches()
    loader.memoryCache?.clear()
    withContext(Dispatchers.IO) { loader.diskCache?.clear() }
}

internal suspend fun probeWithChecker(
    checker: TorrServerChecker?,
    settings: TorrentSettings,
    indexer: TorrentIndexer?,
): TorrServerCheckResult {
    if (checker == null) return TorrServerCheckResult.Unreachable
    if (indexer == null) return checker.check(settings)
    return when (val result = checker.checkIndexer(settings, indexer)) {
        TorrentIndexerCheckResult.Ok -> TorrServerCheckResult.Ok("")
        TorrentIndexerCheckResult.Unauthorized -> TorrServerCheckResult.Unauthorized
        TorrentIndexerCheckResult.Unreachable -> TorrServerCheckResult.Unreachable
        is TorrentIndexerCheckResult.UnexpectedResponse -> TorrServerCheckResult.UnexpectedResponse(result.httpCode)
    }
}
