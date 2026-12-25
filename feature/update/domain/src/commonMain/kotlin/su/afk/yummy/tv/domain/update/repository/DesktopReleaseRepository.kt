package su.afk.yummy.tv.domain.update.repository

import su.afk.yummy.tv.domain.update.model.DesktopRelease

fun interface DesktopReleaseRepository {
    suspend fun latest(includeBeta: Boolean): DesktopRelease
}
