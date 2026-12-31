package su.afk.yummy.tv.data.posts.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import su.afk.yummy.tv.data.posts.dto.YaniPostCategoriesResponseDto
import su.afk.yummy.tv.data.posts.dto.YaniPostDetailsResponseDto
import su.afk.yummy.tv.data.posts.dto.YaniPostVoteBodyDto
import su.afk.yummy.tv.data.posts.dto.YaniPostVoteResponseDto
import su.afk.yummy.tv.data.posts.dto.YaniPostsResponseDto

class YaniPostsApi(
    private val clientProvider: suspend () -> HttpClient,
    private val base: String,
) {
    suspend fun categories(): YaniPostCategoriesResponseDto = clientProvider().get("$base/posts/categories").body()

    suspend fun posts(
        category: String?,
        sort: String,
        limit: Int,
        skip: Int,
    ): YaniPostsResponseDto = clientProvider().get("$base/posts") {
        category?.let { parameter("category", it) }
        parameter("sort", sort)
        parameter("limit", limit)
        parameter("skip", skip)
    }.body()

    suspend fun details(postId: Int): YaniPostDetailsResponseDto = clientProvider().get("$base/posts/$postId").body()

    suspend fun vote(
        postId: Int,
        action: Int,
    ): YaniPostVoteResponseDto = clientProvider().put("$base/posts/$postId/vote") {
        contentType(ContentType.Application.Json)
        setBody(YaniPostVoteBodyDto(action))
    }.body()

    suspend fun removeVote(postId: Int): YaniPostVoteResponseDto =
        clientProvider().delete("$base/posts/$postId/vote").body()
}
