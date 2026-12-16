package su.afk.yummy.community.domain.repository

import su.afk.yummy.community.domain.model.AnimeInfo
import su.afk.yummy.community.domain.model.DiscussionEntry

interface CommunityRepository {
    suspend fun info(id: Int): AnimeInfo
    suspend fun page(id: Int, reviews: Boolean, offset: Int, parent: Int? = null, top: Boolean = false, oldest: Boolean = false): List<DiscussionEntry>
    suspend fun review(id: Int): DiscussionEntry
    suspend fun post(id: Int, text: String, parent: Int?, user: Int)
    suspend fun edit(entry: DiscussionEntry, text: String, user: Int)
    suspend fun remove(entry: DiscussionEntry, user: Int)
    suspend fun vote(entry: DiscussionEntry, action: Int, user: Int)
}
