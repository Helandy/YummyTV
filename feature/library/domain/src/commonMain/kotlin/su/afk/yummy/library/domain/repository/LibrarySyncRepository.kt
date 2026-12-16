package su.afk.yummy.library.domain.repository

import su.afk.yummy.library.domain.model.LibraryList
import su.afk.yummy.library.domain.model.LibrarySnapshot

fun interface LibrarySyncRepository {
    suspend fun refresh(ownerId: Int, list: LibraryList): LibrarySnapshot
}
