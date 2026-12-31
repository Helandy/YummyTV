package su.afk.yummy.tv.ios.episodepush

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.model.unreadBadgeCount
import su.afk.yummy.tv.domain.account.usecase.GetProfileNotificationsUseCase
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.domain.home.usecase.GetRecentlyAiredScheduleUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveLibraryNewEpisodeAnimeIdsUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveWatchedEpisodesUseCase
import su.afk.yummy.tv.domain.home.usecase.SelectLibraryEpisodePushesUseCase
import kotlin.concurrent.Volatile

/**
 * Фоновый и foreground-раннер проверки новых серий на iOS.
 * Объединяет логику Android `NewEpisodePushWorker` (профильные подписки) и `LibraryEpisodePushWorker`
 * (расписание по спискам пользователя) под общей блокировкой [AccountSessionLock.mutex].
 */
internal class IosEpisodePushRunner(
    private val clock: AppClock,
    private val accountSettingsStore: YaniAccountSettingsStore,
    private val settingsStore: SettingsStore,
    private val episodePushSettingsStore: EpisodePushSettingsStore,
    private val getProfileNotifications: GetProfileNotificationsUseCase,
    private val resolveNotificationAnimeId: ResolveNotificationAnimeIdUseCase,
    private val getRecentlyAiredSchedule: GetRecentlyAiredScheduleUseCase,
    private val observeLibraryNewEpisodeAnimeIds: ObserveLibraryNewEpisodeAnimeIdsUseCase,
    private val observeWatchedEpisodes: ObserveWatchedEpisodesUseCase,
    private val selectLibraryEpisodePushes: SelectLibraryEpisodePushesUseCase,
    private val notificationService: IosEpisodeNotificationService,
) {
    @Volatile
    private var lastRunMillis: Long = 0L

    /** Троттлированный запуск при возврате в foreground, чтобы не пропускать серии при редком BGAppRefreshTask. */
    suspend fun runIfDue(): Boolean {
        val now = clock.nowMillis()
        if (now - lastRunMillis < FOREGROUND_MIN_INTERVAL_MS) return true
        return runNow()
    }

    /** Полная проверка профильных и библиотечных уведомлений (вызывается из BGAppRefreshTask). */
    suspend fun runNow(): Boolean = AccountSessionLock.mutex.withLock {
        lastRunMillis = clock.nowMillis()
        val authorized = notificationService.isAuthorized()
        val profileOk = runSuspendCatching { checkProfileNotifications(authorized) }.isSuccess
        val libraryOk = runSuspendCatching { checkLibraryNotifications(authorized) }.isSuccess
        profileOk || libraryOk
    }

    private suspend fun checkProfileNotifications(systemAuthorized: Boolean) {
        val userId = accountSettingsStore.yaniUserId.first()
        if (userId <= 0) return

        val notifications = getProfileNotifications(limit = NOTIFICATIONS_PAGE_SIZE)
        accountSettingsStore.setYaniUnreadNotificationsCount(notifications.unreadBadgeCount())
        val newEpisodeNotifications = notifications.filter { it.isNewEpisode }
        val knownIds = episodePushSettingsStore.knownNotificationIds.first()

        if (knownIds.isEmpty()) {
            episodePushSettingsStore.addKnownNotificationIds(
                newEpisodeNotifications.map(ProfileNotification::id).toSet(),
            )
            return
        }

        val newOnes = newEpisodeNotifications.filterNot { it.id in knownIds }
        val pushEnabled = episodePushSettingsStore.enabled.first() && systemAuthorized
        if (pushEnabled) {
            val nowSeconds = clock.nowMillis() / 1_000L
            for (notification in newOnes) {
                val animeId = notification.animeSlug?.let { slug -> resolveNotificationAnimeId(slug) }
                if (animeId != null) {
                    val lastPush = episodePushSettingsStore.recentPushes.first()[animeId]
                    if (lastPush != null &&
                        lastPush >= nowSeconds - SelectLibraryEpisodePushesUseCase.DEDUP_WINDOW_SECONDS
                    ) {
                        continue
                    }
                }
                notificationService.showNewEpisode(notification, animeId)
                if (animeId != null) {
                    episodePushSettingsStore.recordPush(animeId, nowSeconds)
                }
            }
        }
        episodePushSettingsStore.addKnownNotificationIds(
            newOnes.map(ProfileNotification::id).toSet(),
        )
    }

    private suspend fun checkLibraryNotifications(systemAuthorized: Boolean) {
        val nowSeconds = clock.nowMillis() / 1_000L
        val libraryIds = observeLibraryNewEpisodeAnimeIds(settingsStore.newEpisodesSources.first()).first()
        val selection = selectLibraryEpisodePushes(
            recentlyAired = getRecentlyAiredSchedule(nowSeconds),
            libraryAnimeIds = libraryIds,
            watchedEpisodes = observeWatchedEpisodes().first(),
            knownKeys = episodePushSettingsStore.knownLibraryEpisodeKeys.first(),
            recentPushes = episodePushSettingsStore.recentPushes.first(),
            nowSeconds = nowSeconds,
        )
        val pushEnabled = episodePushSettingsStore.libraryEnabled.first() && systemAuthorized
        if (pushEnabled) {
            for (push in selection.pushes) {
                notificationService.showLibraryEpisode(push)
                episodePushSettingsStore.recordPush(push.animeId, nowSeconds)
            }
        }
        episodePushSettingsStore.setKnownLibraryEpisodeKeys(selection.knownKeys)
    }

    private companion object {
        const val NOTIFICATIONS_PAGE_SIZE = 50
        const val FOREGROUND_MIN_INTERVAL_MS = 30L * 60L * 1_000L
    }
}
