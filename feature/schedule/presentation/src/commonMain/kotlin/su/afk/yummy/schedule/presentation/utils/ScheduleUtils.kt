package su.afk.yummy.schedule.presentation.utils

// Датированные релизы идут по времени, анонсы без даты сохраняют порядок ответа.
internal fun <T> List<T>.orderedReleases(
    epochSeconds: (T) -> Long?,
): List<T> = sortedBy { epochSeconds(it) ?: Long.MAX_VALUE }
