package su.afk.yummy.tv.feature.details.ui.mobile.episodes.utils

import su.afk.yummy.tv.core.common.player.playerDisplayName
import kotlin.math.abs
import kotlin.math.roundToLong

internal fun String.playerLabel(): String = playerDisplayName()

internal fun Long.formatMegabytesOrNull(): String? {
    if (this <= 0L) return null
    val megabytes = toDouble() / (1024.0 * 1024.0)
    return if (megabytes < 100.0) {
        val scaled = (megabytes * 10.0).roundToLong()
        val absScaled = abs(scaled)
        "${absScaled / 10L}.${absScaled % 10L} MB"
    } else {
        "${megabytes.roundToLong()} MB"
    }
}
