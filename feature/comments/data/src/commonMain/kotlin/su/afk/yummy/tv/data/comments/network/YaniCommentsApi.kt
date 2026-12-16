package su.afk.yummy.tv.data.comments.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import su.afk.yummy.community.data.network.YaniDiscussionApi
import su.afk.yummy.tv.data.comments.dto.YaniBooleanResponseDto
import su.afk.yummy.tv.data.comments.dto.YaniClaimCommentBodyDto
import su.afk.yummy.tv.data.comments.dto.YaniCommentResponseDto
import su.afk.yummy.tv.data.comments.dto.YaniCommentsResponseDto
import su.afk.yummy.tv.data.comments.dto.YaniPatchCommentBodyDto
import su.afk.yummy.tv.data.comments.dto.YaniPostCommentBodyDto
import su.afk.yummy.tv.data.comments.dto.YaniVoteCommentBodyDto
import su.afk.yummy.tv.data.comments.dto.YaniVoteCommentResponseDto

class YaniCommentsApi(
    private val clientProvider: suspend () -> HttpClient,
    private val base: String,
) {
    private suspend fun api() = YaniDiscussionApi(clientProvider(), base)

    suspend fun getComments(
        targetType: String,
        targetId: Int,
        limit: Int,
        skip: Int,
        sort: String,
    ): YaniCommentsResponseDto =
        api().comments(targetType, targetId, limit, skip, sort).body()

    suspend fun getCommentChildren(
        commentId: Int,
        skip: Int,
    ): YaniCommentsResponseDto =
        api().children(commentId, skip).body()

    suspend fun addComment(
        targetType: String,
        targetId: Int,
        body: YaniPostCommentBodyDto,
    ): YaniCommentResponseDto =
        withServerMessage {
            api().post(targetType, targetId, body.text, body.parentComment, body.replyToComment).body()
        }

    suspend fun updateComment(
        commentId: Int,
        body: YaniPatchCommentBodyDto,
    ): YaniCommentResponseDto =
        withServerMessage {
            api().edit(commentId, body.text).body()
        }

    suspend fun deleteComment(commentId: Int): YaniBooleanResponseDto =
        withServerMessage {
            api().remove(commentId, review = false).body()
        }

    suspend fun voteComment(
        commentId: Int,
        body: YaniVoteCommentBodyDto,
    ): YaniVoteCommentResponseDto =
        withServerMessage {
            api().vote(commentId, review = false, action = body.action).body()
        }

    suspend fun removeCommentVote(commentId: Int): YaniVoteCommentResponseDto =
        withServerMessage {
            api().vote(commentId, review = false, action = null).body()
        }

    suspend fun reportComment(
        commentId: Int,
        body: YaniClaimCommentBodyDto,
    ): YaniBooleanResponseDto =
        withServerMessage {
            clientProvider().put("$base/comments/$commentId/claim") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }.body()
        }
}
