package su.afk.yummy.tv.feature.player.extractor.common

import io.ktor.http.Url
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags

private const val TAG = PersistedLogTags.PLAYER_EXTRACTOR

fun AnalyticsTracker.logExtractorFailure(
    extractor: String,
    url: String,
    reason: String,
    throwable: Throwable? = null,
) {
    log(TAG, throwable) {
        "$extractor failed at ${url.safeUrlForLog()}: $reason"
    }
}

private fun String.safeUrlForLog(): String =
    runCatching {
        val parsed = Url(this)
        val fileName = parsed.encodedPath
            .substringAfterLast('/')
            .takeIf { it.isNotBlank() }
        buildString {
            append(parsed.protocol.name)
            append("://")
            append(parsed.host.ifBlank { this@safeUrlForLog.substringBefore('/') })
            if (fileName != null) {
                append("/.../")
                append(fileName)
            }
        }
    }.getOrElse {
        substringBefore('?').substringBefore('#')
    }
