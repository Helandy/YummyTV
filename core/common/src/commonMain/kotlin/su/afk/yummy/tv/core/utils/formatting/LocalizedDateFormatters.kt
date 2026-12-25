package su.afk.yummy.tv.core.utils.formatting

/** Дата и время в формате текущей локали («12.10.2026, 18:30» для ru). Вход — Unix-время в секундах. */
expect fun Long.formatLocalizedDateTimeSeconds(): String

/** Дата в формате текущей локали с двузначным годом («12.10.26»). Вход — Unix-время в секундах. */
expect fun Long.formatLocalizedShortDateSeconds(): String

/** Дата в формате текущей локали («12.10.2026»). Вход — Unix-время в секундах. */
expect fun Long.formatLocalizedDateSeconds(): String

/** Дата в формате текущей локали («12.10.2026»). Вход — Unix-время в миллисекундах. */
expect fun Long.formatLocalizedDateMillis(): String

/** Относительное время от [nowMillis] для Unix-секунд. */
expect fun Long.formatRelativeDateTime(nowMillis: Long): String
