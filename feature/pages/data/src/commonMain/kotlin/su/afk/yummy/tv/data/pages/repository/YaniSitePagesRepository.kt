package su.afk.yummy.tv.data.pages.repository

import su.afk.yummy.tv.data.pages.mapper.parsePage
import su.afk.yummy.tv.domain.pages.model.SitePage
import su.afk.yummy.tv.domain.pages.model.SitePageType
import su.afk.yummy.tv.domain.pages.repository.SitePagesRepository

class YaniSitePagesRepository(
    private val fetch: suspend (String) -> String,
    private val language: suspend () -> String,
    private val plainText: (String) -> String,
    private val cached: suspend (String, Long, suspend () -> String) -> String,
) : SitePagesRepository {
    override suspend fun getPage(type: SitePageType): SitePage {
        val key = "pages:${language()}:${type.apiValue}"
        val body = cached(key, SITE_PAGE_TTL_MS) {
            fetch(type.apiValue).also { parsePage(it, plainText) }
        }
        return parsePage(body, plainText)
    }

    private companion object {
        const val SITE_PAGE_TTL_MS = 24 * 60 * 60 * 1000L
    }
}
