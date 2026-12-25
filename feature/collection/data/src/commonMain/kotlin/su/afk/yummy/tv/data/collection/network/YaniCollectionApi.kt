package su.afk.yummy.tv.data.collection.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import su.afk.yummy.tv.data.collection.dto.YaniCollectionDetailResponseDto
import su.afk.yummy.tv.data.collection.dto.YaniCollectionListResponseDto
import su.afk.yummy.tv.data.collection.dto.YaniCollectionMutationResponseDto
import su.afk.yummy.tv.data.collection.dto.YaniCollectionVoteBodyDto
import su.afk.yummy.tv.data.collection.dto.YaniCollectionVoteResponseDto
import su.afk.yummy.tv.data.collection.dto.YaniCreateCollectionBodyDto
import su.afk.yummy.tv.data.collection.dto.YaniCreateCollectionResponseDto
import su.afk.yummy.tv.data.collection.dto.YaniUpdateCollectionBodyDto
import su.afk.yummy.tv.domain.collection.model.CollectionSort

class YaniCollectionApi(
    private val clientProvider: suspend () -> HttpClient,
    private val base: String,
) {
    suspend fun getCollection(id: Int): YaniCollectionDetailResponseDto =
        clientProvider().get("$base/collection/$id").body()

    suspend fun getCollections(
        limit: Int,
        offset: Int,
        sort: CollectionSort,
    ): YaniCollectionListResponseDto =
        clientProvider().get("$base/collection") {
            parameter("limit", limit)
            parameter("offset", offset)
            parameter("sort", sort.apiValue)
        }.body()

    suspend fun createCollection(
        body: YaniCreateCollectionBodyDto,
    ): YaniCreateCollectionResponseDto =
        clientProvider().post("$base/collection") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    suspend fun updateCollection(
        id: Int,
        body: YaniUpdateCollectionBodyDto,
    ): YaniCollectionMutationResponseDto =
        clientProvider().patch("$base/collection/$id") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    suspend fun deleteCollection(id: Int): YaniCollectionMutationResponseDto =
        clientProvider().delete("$base/collection/$id").body()

    suspend fun voteCollection(
        id: Int,
        body: YaniCollectionVoteBodyDto,
    ): YaniCollectionVoteResponseDto =
        clientProvider().put("$base/collection/$id/vote") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    suspend fun removeCollectionVote(id: Int): YaniCollectionVoteResponseDto =
        clientProvider().delete("$base/collection/$id/vote").body()
}
