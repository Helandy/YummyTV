package su.afk.yummy.tv.core.storage.offlinefirst

/**
 * Единственное место, где решается «кэш ещё свежий»: запись, сохранённая в [cachedAt], живёт [ttlMs].
 *
 * Все `isFresh(ttlMs)` кэш-моделей сводятся сюда, поэтому источник времени и правило границы
 * (`0 <= age < ttlMs`) меняются в одной точке. Запись с [cachedAt] в будущем (после перевода
 * системных часов назад) считается протухшей. [nowMs] можно подменить, когда нужно проверить
 * границу TTL без реальных часов.
 */
fun isCacheFresh(
    cachedAt: Long,
    ttlMs: Long,
    nowMs: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
): Boolean = nowMs - cachedAt in 0L until ttlMs
