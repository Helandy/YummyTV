package su.afk.yummy.tv.domain.account.repository

import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary

/** Репозиторий для управления developer-приложениями пользователя в API Yani (`/apps`). */
interface DeveloperAppsRepository {
    suspend fun getApps(
        limit: Int = 100,
        offset: Int = 0,
        forceRefresh: Boolean = false,
    ): List<YaniDevAppSummary>

    suspend fun createApp(
        name: String,
        description: String,
    ): Int
    suspend fun getAppById(appId: Int): YaniDevAppDetails
    suspend fun deleteApp(appId: Int): Boolean
    suspend fun saveApplicationToken(token: String)
    suspend fun refreshQuota()
}
