package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Запросы обсуждений. Проверка владельца применяется только к изменениям. */
class YaniDiscussionApi(
    private val client: HttpClient,
    private val base: String,
    private val authorize: HttpRequestBuilder.() -> Unit = {},
) {
    suspend fun comments(
        type: String,
        id: Int,
        limit: Int,
        skip: Int,
        sort: String,
    ) = client.get("$base/comments/$type/$id") {
        parameter("limit", limit)
        parameter("skip", skip)
        parameter("sort", sort)
    }

    suspend fun children(
        id: Int,
        skip: Int,
    ) = client.get("$base/comments/$id/children") {
        parameter("skip", skip)
    }

    suspend fun reviews(
        id: Int,
        sort: String,
        limit: Int,
        offset: Int,
    ) = client.get("$base/anime/$id/reviews") {
        parameter("sort", sort)
        parameter("limit", limit)
        parameter("offset", offset)
    }

    suspend fun review(id: Int) = client.get("$base/reviews/$id")

    suspend fun post(
        type: String,
        id: Int,
        text: String,
        parent: Int?,
        reply: Int? = null,
    ) = client.post("$base/comments/$type/$id") {
        authorize()
        contentType(ContentType.Application.Json)
        setBody(
            buildJsonObject {
                put("text", text)
                if (parent != null) put("parent_comment", parent)
                if (reply != null) put("reply_to_comment", reply)
            }.toString(),
        )
    }

    suspend fun edit(
        id: Int,
        text: String,
    ) = client.patch("$base/comments/$id") {
        authorize()
        contentType(ContentType.Application.Json)
        setBody(buildJsonObject { put("text", text) }.toString())
    }

    suspend fun remove(
        id: Int,
        review: Boolean,
    ) = client.delete(endpoint(id, review)) {
        authorize()
        if (!review) {
            contentType(ContentType.Application.Json)
            setBody("{}")
        }
    }

    suspend fun vote(
        id: Int,
        review: Boolean,
        action: Int?,
    ) = if (action == null) {
        client.delete(endpoint(id, review) + "/vote") { authorize() }
    } else {
        client.put(endpoint(id, review) + "/vote") {
            authorize()
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("action", action) }.toString())
        }
    }

    private fun endpoint(
        id: Int,
        review: Boolean,
    ) = "$base/${if (review) "reviews" else "comments"}/$id"
}
