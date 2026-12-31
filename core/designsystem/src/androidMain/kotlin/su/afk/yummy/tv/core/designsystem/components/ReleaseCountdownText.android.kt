package su.afk.yummy.tv.core.designsystem.components

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun releaseDateText(
    nextEpisodeAtSeconds: Long?,
    nowEpochSeconds: Long,
): String? {
    val at = nextEpisodeAtSeconds?.takeIf { it > nowEpochSeconds } ?: return null
    val context = LocalContext.current
    return DateUtils.formatDateTime(
        context,
        at * MILLIS_PER_SECOND,
        DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or
            DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL,
    )
}

private const val MILLIS_PER_SECOND = 1_000L
