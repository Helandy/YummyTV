package su.afk.yummy.tv.ios

import androidx.navigation3.runtime.NavKey
import io.ktor.http.Url
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import su.afk.yummy.tv.feature.collection.navigator.CollectionDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodesDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleDestination
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination

/**
 * Мост входящих URL (`yummytv://...` и ссылок сайта YummyAnime) из SwiftUI `.onOpenURL`
 * в Compose-навигацию `IosApp`.
 */
object IosDeepLinkBridge {
    private val mutableIncomingUrls = MutableSharedFlow<String>(replay = 1, extraBufferCapacity = 8)
    internal val incomingUrls: SharedFlow<String> = mutableIncomingUrls.asSharedFlow()

    fun onOpenUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotEmpty()) {
            mutableIncomingUrls.tryEmit(trimmed)
        }
    }

    internal fun consumeReplay() {
        mutableIncomingUrls.resetReplayCache()
    }
}

internal fun parseIosDeepLink(rawUrl: String): NavKey? {
    val parsed = runCatching { Url(rawUrl.trim()) }.getOrNull() ?: return null
    val scheme = parsed.protocol.name.lowercase()
    val host = parsed.host.lowercase()
    val segments = parsed.segments.filter { it.isNotBlank() }

    if (scheme == "yummytv") {
        val lastInt = segments.lastOrNull()?.toIntOrNull()?.takeIf { it > 0 }
        return when (host) {
            "home" -> HomeDestination
            "details", "continue", "play" -> lastInt?.let { DetailsDestination(animeId = it) }
            "episodes" -> lastInt?.let { DetailsEpisodesDestination(animeId = it) }
            "collection" -> lastInt?.let { CollectionDestination(collectionId = it) }
            "downloads" -> VideoDownloadDestination
            "schedule" -> ScheduleDestination
            else -> null
        }
    }

    val isYummyCatalogUrl = (scheme == "https" || scheme == "http") &&
        host in YUMMY_SITE_HOSTS &&
        segments.size >= 3 &&
        segments[0].equals("catalog", ignoreCase = true)
    if (isYummyCatalogUrl) {
        return when (segments[1].lowercase()) {
            "item" -> segments[2].takeIf { it.isNotBlank() }?.let(::DetailsSiteLinkDestination)
            "collection" -> segments[2].toIntOrNull()?.takeIf { it > 0 }?.let(::CollectionDestination)
            else -> null
        }
    }

    return null
}

private val YUMMY_SITE_HOSTS = setOf(
    "yummyani.me",
    "ru.yummyani.me",
    "www.yummyani.me",
    "yani.tv",
    "www.yani.tv",
)
