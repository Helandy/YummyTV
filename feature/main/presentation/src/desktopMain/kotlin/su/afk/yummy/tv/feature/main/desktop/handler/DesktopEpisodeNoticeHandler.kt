package su.afk.yummy.tv.feature.main.desktop.handler

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.model.unreadBadgeCount
import su.afk.yummy.tv.domain.account.usecase.GetProfileNotificationsUseCase
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.domain.home.usecase.GetRecentlyAiredScheduleUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveLibraryNewEpisodeAnimeIdsUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveWatchedEpisodesUseCase
import su.afk.yummy.tv.domain.home.usecase.SelectLibraryEpisodePushesUseCase

/** Check subscriptions and library while a Desktop window is open. Never replay the initial backlog. */
class DesktopEpisodeNoticeHandler(
    private val settings: SettingsStore,
    private val store: EpisodePushSettingsStore,
    private val notifications: GetProfileNotificationsUseCase,
    private val resolve: ResolveNotificationAnimeIdUseCase,
    private val schedule: GetRecentlyAiredScheduleUseCase,
    private val library: ObserveLibraryNewEpisodeAnimeIdsUseCase,
    private val watched: ObserveWatchedEpisodesUseCase,
    private val select: SelectLibraryEpisodePushesUseCase,
) {
    fun notices(owner: Int) = flow {
        while (true) {
            val now = System.currentTimeMillis() / 1000
            if (owner > 0) runSuspendCatching { profile(owner, now) }.getOrNull()?.forEach { emit(it) }
            runSuspendCatching { fromLibrary(owner, now) }.getOrNull()?.forEach { emit(it) }
            delay(3 * 60 * 60 * 1000L)
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun profile(
        owner: Int,
        now: Long,
    ): List<String> {
        val page = notifications()
        if (settings.yaniUserId.first() != owner) return emptyList()
        settings.setYaniUnreadNotificationsCount(page.unreadBadgeCount())
        val known = store.knownNotificationIds.first()
        val fresh = page.filter { it.isNewEpisode && it.id !in known }
        val result = mutableListOf<String>()
        if (known.isNotEmpty() && store.enabled.first()) {
            for (item in fresh) {
                val id = item.animeId ?: item.animeSlug?.let { resolve(it) }
                if (settings.yaniUserId.first() != owner) return emptyList()
                if (id != null) {
                    if ((store.recentPushes.first()[id] ?: 0) >=
                        now - SelectLibraryEpisodePushesUseCase.DEDUP_WINDOW_SECONDS
                    ) {
                        continue
                    }
                    store.recordPush(id, now)
                }
                result.add(item.title.ifBlank { item.subjectTitle.orEmpty() })
            }
        }
        store.addKnownNotificationIds(fresh.map { it.id }.toSet() + 0)
        return result.filter { it.isNotBlank() }
    }

    private suspend fun fromLibrary(
        owner: Int,
        now: Long,
    ): List<String> {
        val ids = library(settings.newEpisodesSources.first()).first()
        if (ids.isEmpty()) return emptyList()
        val selection =
            select(
                schedule(now),
                ids,
                watched().first(),
                store.knownLibraryEpisodeKeys.first(),
                store.recentPushes.first(),
                now,
            )
        if (settings.yaniUserId.first() != owner) return emptyList()
        store.setKnownLibraryEpisodeKeys(selection.knownKeys)
        if (!store.libraryEnabled.first()) return emptyList()
        return selection.pushes.map {
            store.recordPush(it.animeId, now)
            "${it.title} · ${it.episodeNumber}"
        }
    }
}
