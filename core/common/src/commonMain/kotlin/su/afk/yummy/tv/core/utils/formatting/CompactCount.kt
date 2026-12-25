package su.afk.yummy.tv.core.utils.formatting

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Formats a count into a short, app-wide consistent form, e.g. 1100 -> "1.1K", 2_000_000 -> "2M".
 * Matches the abbreviation style used on the details screens.
 */
fun Int.toCompactCount(): String = toLong().toCompactCount()

fun Long.toCompactCount(): String = when {
    this >= 1_000_000 -> "${(this / 1_000_000f).toCompactDecimal()}M"
    this >= 1_000 -> "${(this / 1_000f).toCompactDecimal()}K"
    else -> toString()
}

/** Число без дробной части, если она нулевая, иначе с одним знаком: `2`, `1.1`. Округление до десятых даёт `2`, а не `2.0` и для 1.97. */
fun Float.toCompactDecimal(): String {
    val roundedTenths = (this.toDouble() * 10.0).roundToLong()
    val sign = if (roundedTenths < 0L) "-" else ""
    val absTenths = abs(roundedTenths)
    val whole = absTenths / 10L
    val frac = absTenths % 10L
    return if (frac == 0L) "$sign$whole" else "$sign$whole.$frac"
}

/** Полное число с разделителем разрядов-запятой: 12345 -> "12,345". */
fun Int.toGroupedCount(): String {
    val negative = this < 0
    val digits = abs(toLong()).toString()
    val rem = digits.length % 3
    return buildString(digits.length + digits.length / 3 + if (negative) 1 else 0) {
        if (negative) append('-')
        digits.forEachIndexed { index, ch ->
            if (index > 0 && (index - rem) % 3 == 0) append(',')
            append(ch)
        }
    }
}
