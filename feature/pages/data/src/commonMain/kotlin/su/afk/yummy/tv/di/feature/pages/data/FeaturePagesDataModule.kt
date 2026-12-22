package su.afk.yummy.tv.di.feature.pages.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.utils.formatting.htmlToPlainText
import su.afk.yummy.tv.data.pages.network.YaniPagesApi
import su.afk.yummy.tv.data.pages.repository.YaniSitePagesRepository
import su.afk.yummy.tv.domain.pages.repository.SitePagesRepository

val featurePagesDataModule = module {
    factory { YaniPagesApi(clientProvider = get()) }
    factory {
        val store = get<YaniAccountSettingsStore>()
        val cache = get<DocumentCacheStorage>()
        YaniSitePagesRepository(
            fetch = get<YaniPagesApi>()::getPage,
            language = store::currentLanguageCode,
            plainText = { it.htmlToPlainText() },
            cached = { key, ttl, fetch ->
                cache.getOrFetch(key, ttl, decode = { it }, encode = { it }, fetch = fetch)
            },
        )
    }
    factory<SitePagesRepository> { get<YaniSitePagesRepository>() }
}
