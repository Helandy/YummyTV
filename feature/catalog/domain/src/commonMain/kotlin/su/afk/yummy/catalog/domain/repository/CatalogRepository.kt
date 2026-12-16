package su.afk.yummy.catalog.domain.repository

import su.afk.yummy.catalog.domain.model.CatalogOrder
import su.afk.yummy.catalog.domain.model.Episode
import su.afk.yummy.catalog.domain.model.Title

interface CatalogRepository {
    suspend fun recommendations(): List<Title>
    suspend fun search(query: String, offset: Int, order: CatalogOrder? = null): List<Title>
    suspend fun episodes(id: Int): List<Episode>
    suspend fun additionalEpisodes(malId: Int): List<Episode>
    suspend fun resolveEpisode(episode: Episode): String?
}
