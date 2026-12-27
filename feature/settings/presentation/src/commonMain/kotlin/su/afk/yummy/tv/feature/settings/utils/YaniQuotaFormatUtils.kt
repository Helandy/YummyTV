package su.afk.yummy.tv.feature.settings.utils

/** Форматирует большое число квоты с пробелами по разрядам (например, `8 944 648`). */
fun Long.formatQuotaCount(): String {
    val digits = toString()
    if (digits.length <= 3) return digits
    val sb = StringBuilder(digits.length + digits.length / 3)
    val firstGroup = digits.length % 3
    if (firstGroup > 0) {
        sb.append(digits, 0, firstGroup)
        sb.append(' ')
    }
    var i = firstGroup
    while (i < digits.length) {
        if (i > firstGroup) sb.append(' ')
        sb.append(digits, i, i + 3)
        i += 3
    }
    return sb.toString()
}
