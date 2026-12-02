package su.afk.yummy.tv.feature.home.handler

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.feature.home.model.HomeAnnouncement
import su.afk.yummy.tv.feature.home.model.HomeAnnouncementResult
import su.afk.yummy.tv.feature.home.utils.parseTargetedAnnouncement
import javax.inject.Inject
import javax.inject.Named

/** Читает серверное объявление и строку-сообщение из фичефлагов, помнит прочитанное. */
internal class HomeAnnouncementHandler @Inject constructor(
    private val settingsStore: SettingsStore,
    private val featureToggleProvider: FeatureToggleProvider,
    private val featureToggleUpdateObserver: FeatureToggleUpdateObserver,
    private val analyticsTracker: AnalyticsTracker,
    @param:Named("appVersionName") private val appVersionName: String,
) {
    /** Каждое обновление фичефлагов после старта экрана. */
    fun updates(): Flow<Unit> {
        val initialActivationId = featureToggleUpdateObserver.currentActivationId
        return featureToggleUpdateObserver.updates
            .filter { activationId -> activationId > initialActivationId }
            .map { }
    }

    /** Доп. строка-сообщение с сервера; `null` — не показывается. */
    fun statusMessage(): String? =
        featureToggleProvider.getString(FeatureFlags.statusMessage).trim().ifBlank { null }

    /** Берёт объявление из фичефлагов: показывать его или нет. */
    suspend fun resolve(): HomeAnnouncementResult {
        val targetedConfig = featureToggleProvider.getString(FeatureFlags.announcementV2)
        val announcement = if (targetedConfig.isBlank()) {
            legacyAnnouncement()
        } else {
            parseTargetedAnnouncement(targetedConfig, appVersionName)
        }

        if (announcement == null || announcement.id.isBlank() ||
            announcement.id == "0" || announcement.message.isBlank()
        ) {
            analyticsTracker.log(TAG_ANNOUNCEMENT) { "Skipped: disabled, invalid or outside the target version" }
            return HomeAnnouncementResult.Disabled
        }

        val id = announcement.id
        val lastSeenId = settingsStore.lastSeenAnnouncementId.first()
        if (id == lastSeenId || id == dismissedId) {
            analyticsTracker.log(TAG_ANNOUNCEMENT) { "Skipped: id='$id' already seen" }
            return HomeAnnouncementResult.AlreadySeen
        }
        analyticsTracker.log(TAG_ANNOUNCEMENT) { "Showing: id='$id'" }
        return HomeAnnouncementResult.Show(announcement)
    }

    private fun legacyAnnouncement(): HomeAnnouncement = HomeAnnouncement(
        id = featureToggleProvider.getString(FeatureFlags.announcementId).trim(),
        title = featureToggleProvider.getString(FeatureFlags.announcementTitle).trim().ifBlank { null },
        message = featureToggleProvider.getString(FeatureFlags.announcementMessage).trim(),
        buttonText = featureToggleProvider.getString(FeatureFlags.announcementButton).trim().ifBlank { null },
    )

    // Учитываем закрытие сразу, даже если новое обновление флагов придёт до записи в DataStore.
    private var dismissedId: String? = null

    suspend fun markSeen(id: String) {
        dismissedId = id
        settingsStore.markAnnouncementSeen(id)
    }

    private companion object {
        const val TAG_ANNOUNCEMENT = "HomeAnnouncement"
    }
}
