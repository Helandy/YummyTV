package su.afk.yummy.tv.core.utils.formatting

import kotlin.math.abs

/** Оценка с одним знаком после запятой, усечением без округления: `8.97` -> `8.9`. */
fun Double.formatRating(): String {
    val truncatedTenths = (this * 10.0).toInt()
    val sign = if (truncatedTenths < 0) "-" else ""
    val absTenths = abs(truncatedTenths)
    return "$sign${absTenths / 10}.${absTenths % 10}"
}
