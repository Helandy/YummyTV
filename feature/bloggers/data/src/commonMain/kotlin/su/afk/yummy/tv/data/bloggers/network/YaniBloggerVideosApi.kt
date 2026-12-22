package su.afk.yummy.tv.data.bloggers.network

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.HttpClient
import su.afk.yummy.tv.data.bloggers.dto.BloggerDetailsResponseDto
import su.afk.yummy.tv.data.bloggers.dto.BloggerSubscriptionResponseDto
import su.afk.yummy.tv.data.bloggers.dto.BloggerVideoReactionResponseDto
import su.afk.yummy.tv.data.bloggers.dto.BloggerVideoResponseDto
import su.afk.yummy.tv.data.bloggers.dto.BloggerVideoVoteBodyDto
import su.afk.yummy.tv.data.bloggers.dto.BloggerVideosResponseDto
import su.afk.yummy.tv.data.bloggers.dto.BloggersResponseDto

class YaniBloggerVideosApi(private val clientProvider: suspend () -> HttpClient, private val base: String) {
    suspend fun getVideos(
        category: String,
        bloggerId: Int?,
        sort: String,
        limit: Int,
        offset: Int
    ): BloggerVideosResponseDto =
        clientProvider().get("$base/bloggers/video") {
            parameter("category", category)
            bloggerId?.let { parameter("blogger_id", it) }
            parameter("sort", sort)
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    suspend fun getAnimeVideos(animeId: Int, limit: Int, offset: Int): BloggerVideosResponseDto =
        clientProvider().get("$base/anime/$animeId/bloggervideos") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    suspend fun getDirectory(limit: Int): BloggersResponseDto =
        clientProvider().get("$base/bloggers") { parameter("limit", limit) }.body()

    suspend fun getBlogger(id: Int): BloggerDetailsResponseDto =
        clientProvider().get("$base/bloggers/$id").body()

    suspend fun getVideo(id: Int): BloggerVideoResponseDto =
        clientProvider().get("$base/bloggers/video/$id").body()

    suspend fun subscribe(id: Int): BloggerSubscriptionResponseDto =
        clientProvider().put("$base/bloggers/$id/subscribe").body()

    suspend fun unsubscribe(id: Int): BloggerSubscriptionResponseDto =
        clientProvider().delete("$base/bloggers/$id/subscribe").body()

    suspend fun vote(id: Int, action: String): BloggerVideoReactionResponseDto =
        clientProvider().put("$base/bloggers/video/$id/vote") {
            contentType(ContentType.Application.Json)
            setBody(BloggerVideoVoteBodyDto(action))
        }.body()

    suspend fun removeVote(id: Int): BloggerVideoReactionResponseDto =
        clientProvider().delete("$base/bloggers/video/$id/vote").body()
}
