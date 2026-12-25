package su.afk.yummy.tv.feature.videodownload.ui.mobile.utils

import kotlin.math.abs
import kotlin.math.roundToLong

internal fun Long.formatMegabytesOrNull(): String? {
    if (this <= 0L) return null
    val megabytes = this.toDouble() / BYTES_IN_MEGABYTE
    return if (megabytes < 100.0) {
        "${formatOneDecimal(megabytes)} MB"
    } else {
        "${megabytes.roundToLong()} MB"
    }
}

internal fun Long.formatDiskSize(): String {
    val megabytes = coerceAtLeast(0L).toDouble() / BYTES_IN_MEGABYTE
    if (megabytes < MEGABYTES_IN_GIGABYTE) {
        return if (megabytes == 0.0) {
            "0 MB"
        } else if (megabytes < 100.0) {
            "${formatOneDecimal(megabytes)} MB"
        } else {
            "${megabytes.roundToLong()} MB"
        }
    }

    return "${formatOneDecimal(megabytes / MEGABYTES_IN_GIGABYTE)} GB"
}

private fun formatOneDecimal(value: Double): String {
    val scaled = (value * 10.0).roundToLong()
    val sign = if (scaled < 0L) "-" else ""
    val absScaled = abs(scaled)
    return "$sign${absScaled / 10L}.${absScaled % 10L}"
}

private const val BYTES_IN_MEGABYTE = 1024.0 * 1024.0
private const val MEGABYTES_IN_GIGABYTE = 1024.0
