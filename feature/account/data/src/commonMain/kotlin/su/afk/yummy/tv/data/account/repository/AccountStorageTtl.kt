package su.afk.yummy.tv.data.account.repository

internal const val ACCOUNT_SHORT_TTL_MS = 5 * 60 * 1000L

/** Статистика профиля считается на сервере долго (~4 с на запрос) и меняется редко: держим час. */
internal const val ACCOUNT_STATS_TTL_MS = 60 * 60 * 1000L

/** Уведомления и их счётчики: кэш 5 минут. */
internal const val ACCOUNT_NOTIFICATIONS_TTL_MS = 5 * 60 * 1000L

/** Поиск пользователей (`GET /users`): кэш 1 час. */
internal const val ACCOUNT_USER_SEARCH_TTL_MS = 60 * 60 * 1000L

/** Список друзей несёт время последнего визита: дольше кэшировать — показывать вышедшего друга онлайн. */
internal const val ACCOUNT_FRIENDS_TTL_MS = 15 * 60 * 1000L
internal const val ACCOUNT_MEDIUM_TTL_MS = 30 * 60 * 1000L
internal const val ACCOUNT_LONG_TTL_MS = 6 * 60 * 60 * 1000L
internal const val ANIME_LIST_STATE_TTL_MS = 24 * 60 * 60 * 1000L

/** Агрегированная статистика тайтла (распределение оценок, счётчики списков, коллекции) меняется медленно. */
internal const val ANIME_EXTRAS_TTL_MS = 24 * 60 * 60 * 1000L

/** Оценка пользователя приходит вместе с GET /anime/{id} (TTL 24 ч) и обновляется локально при мутациях. */
internal const val ANIME_USER_RATING_TTL_MS = 24 * 60 * 60 * 1000L

/** Соответствие slug -> animeId не меняется; держим в кэше месяц. */
internal const val NOTIFICATION_SLUG_TTL_MS = 30L * 24 * 60 * 60 * 1000L
internal const val ACCOUNT_PAGE_CACHE_RETENTION_MS = 24 * 60 * 60 * 1000L
