package su.afk.yummy.tv.feature.player.ui.common.android.utils

import java.util.Locale
import kotlin.math.abs

/** Популярные языки для быстрых чипов поиска OpenSubtitles (Mobile и TV). */
val OPEN_SUBTITLES_QUICK_LANGUAGES: List<String> = listOf("ru", "en", "uk", "ja")

const val SUBTITLE_SYNC_OFFSET_STEP_MS: Long = 500L
const val SUBTITLE_SYNC_MIN_OFFSET_MS: Long = -30_000L
const val SUBTITLE_SYNC_MAX_OFFSET_MS: Long = 30_000L

/** Форматирует сдвиг тайминга субтитров в секундах: `0.0 с`, `+0.5 с`, `-1.5 с`. */
fun formatSubtitleSyncOffsetSeconds(offsetMs: Long, secondsSuffix: String): String {
    val seconds = offsetMs / 1000.0
    val formatted = String.format(Locale.US, "%.1f", abs(seconds))
    val sign = when {
        offsetMs > 0L -> "+"
        offsetMs < 0L -> "-"
        else -> ""
    }
    return "$sign$formatted $secondsSuffix"
}
