package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.data.details.network.YaniAnimeApi

/** Репозиторий деталей для тестов: общий запрос на тайтл идёт в собственном IO-скоупе. */
internal fun testDetailsRepository(
    api: YaniAnimeApi,
    animeStorage: AnimeStorage,
    accountStorage: AccountStorage,
    settingsStore: YaniAccountSettingsStore,
): YaniAnimeDetailsRepository = YaniAnimeDetailsRepository(
    api = api,
    animeStorage = animeStorage,
    accountStorage = accountStorage,
    settingsStore = settingsStore,
    detailsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
)
