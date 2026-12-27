package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.data.account.dto.apps.YaniCreateAppBodyDto
import su.afk.yummy.tv.data.account.mapper.toDomain
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.network.YaniAccountException
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

internal class YaniDeveloperAppsRepository(
    private val api: YaniAccountApi,
    private val settingsStore: YaniAccountSettingsStore,
) : DeveloperAppsRepository {

    private val cacheMutex = Mutex()
    private var cachedUserId: Int = 0
    private var cachedApps: List<YaniDevAppSummary>? = null

    override suspend fun getApps(
        limit: Int,
        offset: Int,
        forceRefresh: Boolean,
    ): List<YaniDevAppSummary> = withContext(Dispatchers.IO) {
        val currentUserId = settingsStore.yaniUserId.first()
        if (currentUserId <= 0) return@withContext emptyList()

        if (!forceRefresh && offset == 0) {
            cacheMutex.withLock {
                if (cachedUserId == currentUserId && cachedApps != null) {
                    return@withContext cachedApps.orEmpty()
                }
            }
        }

        try {
            val savedOffset = if (offset == 0) {
                (settingsStore.getYaniDevAppsOffset(currentUserId) / limit) * limit
            } else {
                offset
            }
            var firstFoundOffset: Int? = null
            val ownApps = mutableListOf<YaniDevAppSummary>()

            // Начинаем сразу с сохранённой страницы, где раньше нашлись приложения пользователя.
            scanPages(
                limit = limit,
                startOffset = savedOffset,
                endExclusiveOffset = null,
                currentUserId = currentUserId,
                target = ownApps,
                onFirstFoundOffset = { if (firstFoundOffset == null) firstFoundOffset = it },
            )

            // Если старт с сохранённого offset ничего не нашёл (например, сдвиг из-за удалений),
            // досканируем диапазон 0..<savedOffset.
            if (ownApps.isEmpty() && savedOffset > 0 && offset == 0) {
                scanPages(
                    limit = limit,
                    startOffset = 0,
                    endExclusiveOffset = savedOffset,
                    currentUserId = currentUserId,
                    target = ownApps,
                    onFirstFoundOffset = { if (firstFoundOffset == null) firstFoundOffset = it },
                )
            }

            if (offset == 0) {
                settingsStore.setYaniDevAppsOffset(currentUserId, firstFoundOffset ?: 0)
                cacheMutex.withLock {
                    cachedUserId = currentUserId
                    cachedApps = ownApps.toList()
                }
            }
            ownApps
        } catch (e: YaniAccountException) {
            throw YaniDevAppException(
                message = e.message ?: "Could not load applications",
                cause = e,
                httpStatus = e.httpStatus,
            )
        }
    }

    private suspend fun scanPages(
        limit: Int,
        startOffset: Int,
        endExclusiveOffset: Int?,
        currentUserId: Int,
        target: MutableList<YaniDevAppSummary>,
        onFirstFoundOffset: (Int) -> Unit,
    ) {
        var currentOffset = startOffset
        repeat(MAX_APP_PAGES) {
            if (endExclusiveOffset != null && currentOffset >= endExclusiveOffset) return
            val page = api.getDevApps(limit = limit, offset = currentOffset)
            var foundOnPage = false
            page.asSequence()
                .filter { it.appId > 0 && it.owner?.id == currentUserId }
                .map { it.toDomain() }
                .forEach { app ->
                    foundOnPage = true
                    target += app
                }
            if (foundOnPage) onFirstFoundOffset(currentOffset)
            if (page.size < limit) return
            currentOffset += limit
        }
    }

    override suspend fun createApp(name: String, description: String): Int =
        withContext(Dispatchers.IO) {
            try {
                api.createDevApp(YaniCreateAppBodyDto(name = name, description = description))
            } catch (e: YaniAccountException) {
                throw YaniDevAppException(
                    message = e.message ?: "Could not create application",
                    cause = e,
                    httpStatus = e.httpStatus,
                )
            }
        }

    override suspend fun getAppById(appId: Int): YaniDevAppDetails =
        withContext(Dispatchers.IO) {
            try {
                val details = api.getDevAppById(appId).toDomain()
                val currentUserId = settingsStore.yaniUserId.first()
                if (currentUserId > 0 && details.appId > 0) {
                    cacheMutex.withLock {
                        val existing = cachedApps
                        if (cachedUserId == currentUserId && existing != null && existing.none { it.appId == details.appId }) {
                            cachedApps = existing + YaniDevAppSummary(
                                appId = details.appId,
                                name = details.name,
                                description = details.description,
                                ownerId = currentUserId,
                            )
                        }
                    }
                }
                details
            } catch (e: YaniAccountException) {
                throw YaniDevAppException(
                    message = e.message ?: "Could not load application",
                    cause = e,
                    httpStatus = e.httpStatus,
                )
            }
        }

    override suspend fun deleteApp(appId: Int): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val deleted = api.deleteDevApp(appId)
                if (deleted) {
                    cacheMutex.withLock {
                        cachedApps = cachedApps?.filterNot { it.appId == appId }
                    }
                }
                deleted
            } catch (e: YaniAccountException) {
                throw YaniDevAppException(
                    message = e.message ?: "Could not delete application",
                    cause = e,
                    httpStatus = e.httpStatus,
                )
            }
        }

    override suspend fun saveApplicationToken(token: String) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return
        settingsStore.setYaniApplicationToken(trimmed)
        settingsStore.setYaniAppTokenPromptDismissed(true)
    }

    override suspend fun refreshQuota() = withContext(Dispatchers.IO) {
        api.pingQuota()
    }

    private companion object {
        const val MAX_APP_PAGES = 50
    }
}
