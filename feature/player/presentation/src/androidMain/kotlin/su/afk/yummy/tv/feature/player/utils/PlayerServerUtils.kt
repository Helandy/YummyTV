package su.afk.yummy.tv.feature.player.utils

import su.afk.yummy.tv.feature.player.PlayerState
import java.net.SocketTimeoutException

internal fun PlayerState.Event.PlaybackError.isServerTimeout(): Boolean =
    errorCode == "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT" ||
        httpStatusCode == 408 || httpStatusCode == 504 ||
        generateSequence(throwable) { it.cause }.take(12).any { it is SocketTimeoutException }

/** Автопереход сохраняет качество. Вручную можно выбрать и сервер с другим набором разрешений. */
internal fun PlayerState.State.switchServer(server: String?, positionMs: Long): PlayerState.State? {
    val current = servers ?: return null
    if (isOfflinePlayback || streamUrl == null || server == current.selected) return null
    val quality = activeQuality(this) ?: return null
    val failed = if (server == null) current.failed + current.selected else emptySet()
    val next = server ?: current.streams.entries.firstOrNull { (name, ladder) ->
        name !in failed && quality in ladder && ladder[quality] != streamQualityMap?.get(quality)
    }?.key ?: return null
    val ladder = current.streams[next] ?: return null
    val height = quality.qualityHeight() ?: return null
    val selected = quality.takeIf { it in ladder }
        ?: ladder.keys.lastOrNull { (it.qualityHeight() ?: Int.MAX_VALUE) <= height }
        ?: ladder.keys.firstOrNull() ?: return null
    val position = if (server == null && positionMs <= 0L) {
        maxOf(playbackPositionMs, resumeFromMs, 0L)
    } else {
        positionMs.coerceAtLeast(0L)
    }
    return copy(
        servers = current.copy(selected = next, failed = failed, confirmed = false),
        streamQualityMap = ladder,
        streamUrl = ladder.getValue(selected),
        selectedQuality = selected,
        resumeFromMs = position,
        playbackPositionMs = position,
        retryKey = retryKey + 1,
        playerError = null,
        isPlaybackRecovering = false,
    )
}
