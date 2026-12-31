package su.afk.yummy.tv.domain.settings.repository

import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings

interface TorrServerProbeRepository {
    suspend fun probe(
        settings: TorrentSettings,
        index: TorrentIndexer?,
    ): TorrServerCheckResult
    suspend fun check(address: String): TorrServerCheckResult
}
