package su.afk.yummy.tv.feature.settings.ui.mobile.utils

import androidx.compose.runtime.Composable

@Composable
internal expect fun rememberPlatformRestartApplication(): () -> Boolean

@Composable
internal expect fun rememberPlatformColdRestartApplication(): () -> Boolean

@Composable
internal expect fun rememberPlatformShareLogs(onFallbackSave: () -> Unit): (uri: String) -> Unit

@Composable
internal expect fun rememberIsDebugBuild(): Boolean

internal fun formatShortFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return if (unitIndex == 0) {
        "$bytes B"
    } else {
        val tenths = kotlin.math.round(value * 10.0).toLong()
        val whole = tenths / 10L
        val frac = tenths % 10L
        if (frac == 0L) "$whole ${units[unitIndex]}" else "$whole.$frac ${units[unitIndex]}"
    }
}
