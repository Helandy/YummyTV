package su.afk.yummy.tv.ios.episodepush

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.home.model.LibraryEpisodePush
import kotlin.coroutines.resume

/**
 * Показывает локальные уведомления о новых сериях через `UNUserNotificationCenter`
 * и прокидывает диплинк в `userInfo["deeplink"]` для перехода при нажатии.
 */
internal class IosEpisodeNotificationService {

    suspend fun isAuthorized(): Boolean = suspendCancellableCoroutine { continuation ->
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                val allowed = status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional ||
                    status == UNAuthorizationStatusEphemeral
                if (continuation.isActive) {
                    continuation.resume(allowed)
                }
            }
    }

    fun showNewEpisode(
        notification: ProfileNotification,
        animeId: Int?,
    ) {
        val deepLink = if (animeId != null) "yummytv://continue/$animeId" else "yummytv://home"
        scheduleLocalNotification(
            identifier = "yummytv.profile.episode.${notification.id}",
            title = notification.title.ifBlank { notification.type },
            body = notification.text,
            deepLink = deepLink,
        )
    }

    fun showLibraryEpisode(push: LibraryEpisodePush) {
        scheduleLocalNotification(
            identifier = "yummytv.library.episode.${push.animeId}",
            title = push.title,
            body = formatLibraryEpisodeBody(push.episodeNumber),
            deepLink = "yummytv://continue/${push.animeId}",
        )
    }

    private fun scheduleLocalNotification(
        identifier: String,
        title: String,
        body: String,
        deepLink: String,
    ) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(UNNotificationSound.defaultSound())
            setUserInfo(mapOf("deeplink" to deepLink))
        }
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = identifier,
            content = content,
            trigger = null,
        )
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request, withCompletionHandler = null)
    }

    private fun formatLibraryEpisodeBody(episodeNumber: Int): String {
        val lang = (NSLocale.preferredLanguages.firstOrNull() as? String)?.lowercase().orEmpty()
        return when {
            lang.startsWith("uk") -> "Вийшла $episodeNumber серія"
            lang.startsWith("ru") -> "Вышла $episodeNumber серия"
            else -> "Episode $episodeNumber is out"
        }
    }
}
