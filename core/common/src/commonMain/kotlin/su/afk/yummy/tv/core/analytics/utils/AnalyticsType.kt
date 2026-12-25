package su.afk.yummy.tv.core.analytics.utils

/** Короткое имя класса исключения для аналитики (или "unknown", если недоступно). */
fun Throwable.analyticsType(): String =
    this::class.simpleName?.takeIf { it.isNotBlank() } ?: "unknown"
