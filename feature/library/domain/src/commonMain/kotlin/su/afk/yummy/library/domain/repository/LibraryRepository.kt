package su.afk.yummy.library.domain.repository

import su.afk.yummy.catalog.domain.model.Title
import su.afk.yummy.library.domain.model.LibraryList
import su.afk.yummy.library.domain.model.LibrarySnapshot
import su.afk.yummy.library.domain.model.Membership

interface LibraryRepository : LibrarySyncRepository {
    override suspend fun refresh(ownerId: Int, list: LibraryList) = LibrarySnapshot(titles(ownerId, list))

    suspend fun titles(ownerId: Int, list: LibraryList): List<Title>
    suspend fun membership(ownerId: Int, animeId: Int): Membership
    suspend fun setList(ownerId: Int, animeId: Int, list: LibraryList?)
    suspend fun setFavorite(ownerId: Int, animeId: Int, enabled: Boolean)
    suspend fun saveProgress(ownerId: Int, videoId: Int, seconds: Int, duration: Int): Boolean
}
