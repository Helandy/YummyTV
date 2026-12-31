package su.afk.yummy.tv.feature.videodownload

/** Ограничивает долю прогресса для индикаторов, включая повреждённые значения из кеша. */
fun progressFraction(
    completed: Long,
    total: Long,
): Float = (completed.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
