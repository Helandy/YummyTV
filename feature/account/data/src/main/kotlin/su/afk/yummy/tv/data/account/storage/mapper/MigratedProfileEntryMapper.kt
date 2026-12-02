package su.afk.yummy.tv.data.account.storage.mapper

import su.afk.yummy.tv.core.storage.account.AccountProfileEntry
import su.afk.yummy.tv.domain.account.model.YaniAccount

/** Сохраняет имя зрителя из старых настроек до первого обновления профиля. */
internal fun YaniAccount.toMigratedProfileEntry(key: String) = AccountProfileEntry(
    profileKey = key,
    userId = id,
    nickname = nickname,
    avatarUrl = avatarUrl,
    cachedAt = 0,
)
