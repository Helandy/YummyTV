package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.media3.common.PlaybackException
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.analyticsType
import su.afk.yummy.tv.feature.player.ui.common.android.utils.causeSummary
import su.afk.yummy.tv.feature.player.ui.common.android.utils.httpStatusCode
import su.afk.yummy.tv.feature.player.ui.common.android.utils.xVdHeader

fun PlaybackException.toPlaybackErrorEvent(positionMs: Long): PlayerState.Event.PlaybackError =
    PlayerState.Event.PlaybackError(
        message = localizedMessage
            ?: message
            ?: errorCodeName,
        errorCode = errorCodeName.takeIf { it.isNotBlank() },
        errorType = analyticsType(),
        positionMs = positionMs,
        cause = causeSummary(),
        httpStatusCode = httpStatusCode(),
        xVd = xVdHeader(),
        throwable = this,
    )
