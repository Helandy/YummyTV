package su.afk.yummy.tv.domain.settings.repository

import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult

fun interface TorrServerProbeRepository {
    suspend fun check(address: String): TorrServerCheckResult
}
