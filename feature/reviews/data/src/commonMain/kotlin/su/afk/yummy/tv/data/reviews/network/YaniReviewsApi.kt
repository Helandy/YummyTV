package su.afk.yummy.tv.data.reviews.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import su.afk.yummy.community.data.network.YaniDiscussionApi
import su.afk.yummy.tv.data.reviews.dto.YaniBooleanResponseDto
import su.afk.yummy.tv.data.reviews.dto.YaniReviewResponseDto
import su.afk.yummy.tv.data.reviews.dto.YaniReviewVoteResponseDto
import su.afk.yummy.tv.data.reviews.dto.YaniReviewsFeedResponseDto
import su.afk.yummy.tv.data.reviews.dto.YaniReviewsPageResponseDto

class YaniReviewsApi(private val clientProvider: suspend () -> HttpClient, private val base: String) {
    private suspend fun api() = YaniDiscussionApi(clientProvider(), base)

    suspend fun getReviews(
        sort: String,
        limit: Int,
        offset: Int,
    ): YaniReviewsFeedResponseDto =
        clientProvider().get("$base/reviews") {
            parameter("sort", sort)
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    suspend fun getAnimeReviews(
        animeId: Int,
        sort: String,
        limit: Int,
        offset: Int
    ): YaniReviewsPageResponseDto =
        api().reviews(animeId, sort, limit, offset).body()

    suspend fun getReview(reviewId: Int): YaniReviewResponseDto =
        api().review(reviewId).body()

    suspend fun delete(reviewId: Int): YaniBooleanResponseDto =
        api().remove(reviewId, review = true).body()

    suspend fun vote(reviewId: Int, action: Int): YaniReviewVoteResponseDto =
        api().vote(reviewId, review = true, action = action).body()

    suspend fun removeVote(reviewId: Int): YaniReviewVoteResponseDto =
        api().vote(reviewId, review = true, action = null).body()

}
