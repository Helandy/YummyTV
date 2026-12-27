package su.afk.yummy.tv.data.account.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.data.account.dto.apps.YaniCreateAppBodyDto
import su.afk.yummy.tv.data.account.dto.apps.YaniCreateAppResponseDto
import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppDetailsDto
import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppDetailsResponseDto
import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppSummaryDto
import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppsResponseDto
import su.afk.yummy.tv.data.account.dto.auth.YaniPasswordChangeBodyDto
import su.afk.yummy.tv.data.account.dto.auth.YaniPasswordChangeResponseDto
import su.afk.yummy.tv.data.account.dto.auth.YaniPasswordResetBodyDto
import su.afk.yummy.tv.data.account.dto.auth.YaniRegistrationBodyDto
import su.afk.yummy.tv.data.account.dto.auth.YaniRegistrationVerifyBodyDto
import su.afk.yummy.tv.data.account.dto.auth.YaniRegistrationVerifyResponseDto
import su.afk.yummy.tv.data.account.dto.auth.YaniTokenResponseDto
import su.afk.yummy.tv.data.account.dto.auth.YaniUnlinkAccountResponseDto
import su.afk.yummy.tv.data.account.dto.collections.YaniCollectionSummaryDto
import su.afk.yummy.tv.data.account.dto.collections.YaniCollectionsResponseDto
import su.afk.yummy.tv.data.account.dto.collections.YaniUserCollectionsResponseDto
import su.afk.yummy.tv.data.account.dto.common.YaniBooleanResponseDto
import su.afk.yummy.tv.data.account.dto.common.YaniErrorResponseDto
import su.afk.yummy.tv.data.account.dto.common.YaniSuccessObjectResponseDto
import su.afk.yummy.tv.data.account.dto.lists.YaniAnimeListStatDto
import su.afk.yummy.tv.data.account.dto.lists.YaniAnimeListStateDto
import su.afk.yummy.tv.data.account.dto.lists.YaniAnimeListStateResponseDto
import su.afk.yummy.tv.data.account.dto.lists.YaniAnimeListStatsResponseDto
import su.afk.yummy.tv.data.account.dto.lists.YaniUserAnimeDto
import su.afk.yummy.tv.data.account.dto.lists.YaniUserListResponseDto
import su.afk.yummy.tv.data.account.dto.notifications.YaniNotificationAnimeResponseDto
import su.afk.yummy.tv.data.account.dto.notifications.YaniNotificationCountsResponseDto
import su.afk.yummy.tv.data.account.dto.notifications.YaniNotificationsResponseDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniCreatePasskeyBodyDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyAuthBodyDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyAuthResponseDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyChallengeDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyChallengeResponseDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyGenDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyGenResponseDto
import su.afk.yummy.tv.data.account.dto.profile.YaniOnlineBodyDto
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileDto
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileResponseDto
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileUpdateBodyDto
import su.afk.yummy.tv.data.account.dto.rating.YaniAnimeUserRatingDto
import su.afk.yummy.tv.data.account.dto.rating.YaniAnimeUserRatingResponseDto
import su.afk.yummy.tv.data.account.dto.rating.YaniRateBodyDto
import su.afk.yummy.tv.data.account.dto.rating.YaniRatingBucketDto
import su.afk.yummy.tv.data.account.dto.rating.YaniRatingResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniFriendshipResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniUserFriendsResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniUserPostsResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniUserProfileResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniUserReviewsResponseDto
import su.afk.yummy.tv.data.account.dto.social.YaniUsersResponseDto
import su.afk.yummy.tv.data.account.dto.stats.YaniUserStatsGenresResponseDto
import su.afk.yummy.tv.data.account.dto.stats.YaniUserStatsListsResponseDto
import su.afk.yummy.tv.data.account.dto.stats.YaniUserStatsRatingsResponseDto
import su.afk.yummy.tv.data.account.dto.stats.YaniUserStatsTypesResponseDto
import su.afk.yummy.tv.data.account.dto.video.YaniDeleteVideosBodyDto
import su.afk.yummy.tv.data.account.dto.video.YaniPostVideoBodyDto
import su.afk.yummy.tv.data.account.dto.video.YaniPostVideoItemDto
import su.afk.yummy.tv.data.account.dto.video.YaniPutVideoBodyDto
import su.afk.yummy.tv.data.account.dto.video.YaniVideoSubscribeResponseDto
import su.afk.yummy.tv.data.account.dto.video.YaniVideoSubscriptionsResponseDto
import su.afk.yummy.tv.data.account.mapper.toSubscribeSuccess
import su.afk.yummy.tv.data.account.repository.YaniMembershipRepository
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider


class YaniAccountApi(
    private val clientProvider: suspend () -> HttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val appClock: AppClock,
) {

    suspend fun unlinkAccount(provider: LinkedAccountProvider): Boolean {
        val response = clientProvider()
            .delete("$YANI_BASE_URL/profile/login/${provider.apiValue}")
            .body<YaniUnlinkAccountResponseDto>()
            .response
        return (response as? JsonPrimitive)?.booleanOrNull != false
    }

    suspend fun login(login: String, password: String, captchaResponse: String? = null): String {
        analyticsTracker.log(TAG) { "POST /profile/login" }
        return YaniLoginRepository(clientProvider(), YaniApiJson, "$YANI_BASE_URL/profile")
            .login(login, password, captchaResponse) { status ->
                analyticsTracker.log(TAG) { "POST /profile/login status=$status" }
            }
    }

    suspend fun getPasskeyCreationParams(): YaniPasskeyGenDto {
        analyticsTracker.log(TAG) { "GET /profile/passkeys/gen" }
        val response = clientProvider().get("$YANI_BASE_URL/profile/passkeys/gen") {
            expectSuccess = false
        }
        analyticsTracker.log(TAG) { "GET /profile/passkeys/gen status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not generate passkey options" } },
                code = error.errorCode,
            )
        }
        return response.body<YaniPasskeyGenResponseDto>().response
    }

    suspend fun registerPasskey(body: YaniCreatePasskeyBodyDto) {
        analyticsTracker.log(TAG) { "POST /profile/passkeys" }
        val response = clientProvider().post("$YANI_BASE_URL/profile/passkeys") {
            expectSuccess = false
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        analyticsTracker.log(TAG) { "POST /profile/passkeys status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not save passkey" } },
                code = error.errorCode,
            )
        }
    }

    suspend fun getPasskeyChallenge(): YaniPasskeyChallengeDto {
        analyticsTracker.log(TAG) { "GET /profile/passkeys/challenge" }
        val response = clientProvider().get("$YANI_BASE_URL/profile/passkeys/challenge") {
            expectSuccess = false
        }
        analyticsTracker.log(TAG) { "GET /profile/passkeys/challenge status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not request passkey challenge" } },
                code = error.errorCode,
            )
        }
        return response.body<YaniPasskeyChallengeResponseDto>().response
    }

    suspend fun loginWithPasskey(body: YaniPasskeyAuthBodyDto): String {
        val response = try {
            analyticsTracker.log(TAG) { "POST /profile/passkeys/auth" }
            clientProvider().post("$YANI_BASE_URL/profile/passkeys/auth") {
                expectSuccess = false
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        } catch (e: ClientRequestException) {
            analyticsTracker.log(TAG) { "POST /profile/passkeys/auth failed status=${e.response.status.value}" }
            if (e.response.status.value == CAPTCHA_ERROR_CODE) throw YaniCaptchaRequiredException()
            throw e
        }
        analyticsTracker.log(TAG) { "POST /profile/passkeys/auth status=${response.status.value}" }

        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            if (error.isCaptchaRequired(response.status)) throw YaniCaptchaRequiredException()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not sign in with passkey" } },
                code = error.errorCode,
            )
        }

        val result = response.body<YaniPasskeyAuthResponseDto>().response
        if (!result.success || result.token.isBlank()) {
            throw YaniAccountException("Could not sign in with passkey")
        }
        return result.token
    }

    suspend fun register(body: YaniRegistrationBodyDto) {
        val response = try {
            analyticsTracker.log(TAG) { "POST /users" }
            clientProvider().post("$YANI_BASE_URL/users") {
                expectSuccess = false // статус и тело ошибки разбираются ниже
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        } catch (error: ClientRequestException) {
            if (error.response.status.value == CAPTCHA_ERROR_CODE) {
                throw YaniCaptchaRequiredException()
            }
            throw error
        }

        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            if (error.isCaptchaRequired(response.status)) throw YaniCaptchaRequiredException()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not register user" } },
                code = error.errorCode,
            )
        }

        if (!response.body<YaniSuccessObjectResponseDto>().response.success) {
            throw YaniAccountException("Could not register user")
        }
    }

    suspend fun verifyRegistration(hash: String): String {
        analyticsTracker.log(TAG) { "POST /users/registration-verify" }
        val result = clientProvider().post("$YANI_BASE_URL/users/registration-verify") {
            contentType(ContentType.Application.Json)
            setBody(YaniRegistrationVerifyBodyDto(hash = hash))
        }.body<YaniRegistrationVerifyResponseDto>().response
        if (!result.success || result.token.isBlank()) {
            throw YaniAccountException("Could not verify registration")
        }
        return result.token
    }

    suspend fun refreshToken(): String =
        clientProvider().get("$YANI_BASE_URL/profile/token")
            .body<YaniTokenResponseDto>().response.token

    suspend fun getProfile(token: String? = null): YaniProfileDto =
        clientProvider().get("$YANI_BASE_URL/profile") {
            if (!token.isNullOrBlank()) {
                header(HttpHeaders.Authorization, YANI_AUTHORIZATION_PREFIX + token.trim())
            }
        }.body<YaniProfileResponseDto>().response

    suspend fun updateOnline(deviceHash: String) {
        analyticsTracker.log(TAG) { "POST /profile/online" }
        val result = clientProvider().post("$YANI_BASE_URL/profile/online") {
            contentType(ContentType.Application.Json)
            setBody(YaniOnlineBodyDto(hash = deviceHash))
        }.body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not update online status")
    }

    suspend fun getUserProfile(userId: Int): YaniUserProfileResponseDto =
        clientProvider().get("$YANI_BASE_URL/users/id$userId") {
            parameter("need_counts", true)
        }.body()

    suspend fun searchUsers(query: String, limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/users") {
            parameter("nickname", query)
            parameter("order_by", "a_z")
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniUsersResponseDto>().response.items

    suspend fun getUserProfileByNickname(nickname: String): YaniUserProfileResponseDto =
        clientProvider().get("$YANI_BASE_URL/users/$nickname") {
            parameter("need_counts", true)
        }.body()

    suspend fun getFriendshipStatus(userId: Int, friendId: Int): String? =
        try {
            clientProvider().get("$YANI_BASE_URL/users/$userId/friends/$friendId")
                .body<YaniFriendshipResponseDto>().response.status
        } catch (error: ClientRequestException) {
            if (error.response.status == HttpStatusCode.NotFound) null else throw error
        }

    suspend fun addFriend(userId: Int, friendId: Int) {
        val result = clientProvider().put("$YANI_BASE_URL/users/$userId/friends/$friendId")
            .body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not add friend")
    }

    suspend fun removeFriend(userId: Int, friendId: Int) {
        val result = clientProvider().delete("$YANI_BASE_URL/users/$userId/friends/$friendId")
            .body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not remove friend")
    }

    suspend fun logout() {
        clientProvider().post("$YANI_BASE_URL/profile/logout")
    }

    suspend fun updateProfile(body: YaniProfileUpdateBodyDto) {
        val result = clientProvider().patch("$YANI_BASE_URL/profile") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not update profile")
    }

    suspend fun uploadAvatar(userId: Int, bytes: ByteArray) {
        val result = clientProvider().put("$YANI_BASE_URL/users/$userId/avatar") {
            contentType(ContentType.Application.OctetStream)
            setBody(bytes)
        }.body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not upload avatar")
    }

    suspend fun deleteAvatar(userId: Int) {
        val result = clientProvider().delete("$YANI_BASE_URL/users/$userId/avatar")
            .body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not delete avatar")
    }

    suspend fun uploadBanner(userId: Int, bytes: ByteArray) {
        val result = clientProvider().put("$YANI_BASE_URL/users/$userId/banner") {
            contentType(ContentType.Application.OctetStream)
            setBody(bytes)
        }.body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not upload banner")
    }

    suspend fun deleteBanner(userId: Int) {
        val result = clientProvider().delete("$YANI_BASE_URL/users/$userId/banner")
            .body<YaniBooleanResponseDto>().response
        if (!result) throw YaniAccountException("Could not delete banner")
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): String {
        val response = clientProvider().patch("$YANI_BASE_URL/profile/password") {
            contentType(ContentType.Application.Json)
            setBody(YaniPasswordChangeBodyDto(oldPassword, newPassword))
        }.body<YaniPasswordChangeResponseDto>().response
        if (!response.success || response.token.isBlank()) {
            throw YaniAccountException("Could not change password")
        }
        return response.token
    }

    suspend fun requestPasswordReset(email: String, captchaResponse: String?) {
        val response = try {
            clientProvider().post("$YANI_BASE_URL/profile/reset-password") {
                expectSuccess = false // статус и тело ошибки разбираются ниже
                contentType(ContentType.Application.Json)
                setBody(YaniPasswordResetBodyDto(email, captchaResponse))
            }
        } catch (error: ClientRequestException) {
            if (error.response.status.value == CAPTCHA_ERROR_CODE) throw YaniCaptchaRequiredException()
            throw error
        }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            if (error.isCaptchaRequired(response.status)) throw YaniCaptchaRequiredException()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not request password reset" } },
                code = error.errorCode,
            )
        }
        if (!response.body<YaniSuccessObjectResponseDto>().response.success) {
            throw YaniAccountException("Could not request password reset")
        }
    }

    suspend fun getUserList(userId: Int, listId: Int): List<YaniUserAnimeDto> =
        clientProvider().get("$YANI_BASE_URL/users/$userId/lists/$listId")
            .body<YaniUserListResponseDto>()
            .response

    suspend fun getAllUserLists(userId: Int): List<YaniUserAnimeDto> =
        clientProvider().get("$YANI_BASE_URL/users/$userId/lists")
            .body<YaniUserListResponseDto>()
            .response

    suspend fun getUserFriends(userId: Int, limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/friends") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniUserFriendsResponseDto>().response

    suspend fun getUserReviews(userId: Int, limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/reviews") {
            parameter("type", "approved")
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniUserReviewsResponseDto>().response

    suspend fun getUserPosts(userId: Int, limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/posts") {
            parameter("user_id", userId)
            parameter("status", "published")
            parameter("sort", "new")
            parameter("limit", limit)
            parameter("skip", offset)
        }.body<YaniUserPostsResponseDto>().response

    suspend fun getUserCollections(userId: Int, limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/collections") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniUserCollectionsResponseDto>().response.orEmpty()

    suspend fun getAnimeListState(animeId: Int): YaniAnimeListStateDto =
        clientProvider().get("$YANI_BASE_URL/anime/$animeId/list")
            .body<YaniAnimeListStateResponseDto>()
            .response

    private val membership = YaniMembershipRepository({ appClock.nowMillis() / 1_000L }) { path, verb, body ->
        clientProvider().request("$YANI_BASE_URL/$path") {
            method = verb
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun setAnimeList(animeId: Int, listId: Int) = membership.setList(animeId, listId)

    suspend fun removeAnimeList(animeId: Int) = membership.setList(animeId, null)

    suspend fun setFavorite(animeId: Int) = membership.setFavorite(animeId, true)

    suspend fun removeFavorite(animeId: Int) = membership.setFavorite(animeId, false)

    suspend fun markWatched(
        videoId: Int,
        timeSeconds: Int,
        durationSeconds: Int,
        times: List<Int>,
    ): Boolean =
        clientProvider().put("$YANI_BASE_URL/video/$videoId") {
            contentType(ContentType.Application.Json)
            setBody(
                YaniPutVideoBodyDto(
                    time = timeSeconds,
                    duration = durationSeconds,
                    times = times,
                ),
            )
        }.body<YaniBooleanResponseDto>().response

    suspend fun syncWatched(videos: List<YaniPostVideoItemDto>): Boolean =
        clientProvider().post("$YANI_BASE_URL/video") {
            contentType(ContentType.Application.Json)
            setBody(YaniPostVideoBodyDto(videos))
        }.body<YaniBooleanResponseDto>().response

    suspend fun removeWatched(videoIds: List<Int>): Boolean =
        clientProvider().delete("$YANI_BASE_URL/video") {
            contentType(ContentType.Application.Json)
            setBody(YaniDeleteVideosBodyDto(videoIds))
        }.body<YaniBooleanResponseDto>().response

    suspend fun getRatingBuckets(animeId: Int): List<YaniRatingBucketDto> =
        clientProvider().get("$YANI_BASE_URL/anime/$animeId/rates")
            .body<YaniRatingResponseDto>()
            .response

    suspend fun getAnimeListStats(animeId: Int): List<YaniAnimeListStatDto> =
        clientProvider().get("$YANI_BASE_URL/anime/$animeId/lists")
            .body<YaniAnimeListStatsResponseDto>()
            .response

    suspend fun getUserRating(animeId: Int): YaniAnimeUserRatingDto =
        clientProvider().get("$YANI_BASE_URL/anime/$animeId")
            .body<YaniAnimeUserRatingResponseDto>()
            .response

    suspend fun setRating(animeId: Int, rating: Int) {
        clientProvider().put("$YANI_BASE_URL/anime/$animeId/rate") {
            contentType(ContentType.Application.Json)
            setBody(YaniRateBodyDto(rating.coerceIn(1, 10)))
        }
    }

    suspend fun deleteRating(animeId: Int) {
        clientProvider().delete("$YANI_BASE_URL/anime/$animeId/rate")
    }

    suspend fun getAnimeCollections(
        animeId: Int,
        limit: Int,
        offset: Int,
    ): List<YaniCollectionSummaryDto> =
        clientProvider().get("$YANI_BASE_URL/anime/$animeId/collections") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniCollectionsResponseDto>().response

    suspend fun setSubscribed(videoId: Int): Boolean =
        clientProvider().put("$YANI_BASE_URL/video/$videoId/subscribe")
            .body<YaniVideoSubscribeResponseDto>()
            .toSubscribeSuccess(expectedSubscribed = true)

    suspend fun removeSubscribed(videoId: Int): Boolean =
        clientProvider().delete("$YANI_BASE_URL/video/$videoId/subscribe")
            .body<YaniVideoSubscribeResponseDto>()
            .toSubscribeSuccess(expectedSubscribed = false)

    suspend fun getSubscriptions(userId: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/lists/subs")
            .body<YaniVideoSubscriptionsResponseDto>()
            .response

    suspend fun getUserStatsGenres(userId: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/stats/genres")
            .body<YaniUserStatsGenresResponseDto>()
            .response

    suspend fun getUserStatsRatings(userId: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/stats/ratings")
            .body<YaniUserStatsRatingsResponseDto>()
            .response

    suspend fun getUserStatsLists(userId: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/stats/lists")
            .body<YaniUserStatsListsResponseDto>()
            .response

    suspend fun getUserStatsTypes(userId: Int) =
        clientProvider().get("$YANI_BASE_URL/users/$userId/stats/types-v2")
            .body<YaniUserStatsTypesResponseDto>()
            .response

    suspend fun getNotifications(limit: Int, offset: Int) =
        clientProvider().get("$YANI_BASE_URL/profile/notifications") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body<YaniNotificationsResponseDto>().response

    suspend fun getNotificationCounts() =
        clientProvider().get("$YANI_BASE_URL/profile/notifications/counts")
            .body<YaniNotificationCountsResponseDto>()
            .response

    suspend fun getNotificationAnimeId(slug: String): Int? =
        clientProvider().get("$YANI_BASE_URL/anime/$slug")
            .body<YaniNotificationAnimeResponseDto>()
            .response
            .animeId

    suspend fun markNotificationRead(id: Int): Boolean =
        clientProvider().post("$YANI_BASE_URL/profile/notifications/$id/read")
            .body<YaniBooleanResponseDto>()
            .response

    suspend fun markAllNotificationsRead(): Boolean {
        val response = clientProvider().post("$YANI_BASE_URL/profile/notifications/read") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { })
        }
        return response.body<YaniBooleanResponseDto>().response
    }

    suspend fun deleteNotification(id: Int): Boolean =
        clientProvider().delete("$YANI_BASE_URL/profile/notifications/$id")
            .body<YaniBooleanResponseDto>()
            .response

    suspend fun deleteAllNotifications(): Boolean =
        clientProvider().delete("$YANI_BASE_URL/profile/notifications")
            .body<YaniBooleanResponseDto>()
            .response

    suspend fun getDevApps(limit: Int, offset: Int): List<YaniDevAppSummaryDto> {
        analyticsTracker.log(TAG) { "GET /apps limit=$limit offset=$offset" }
        val response = clientProvider().get("$YANI_BASE_URL/apps") {
            expectSuccess = false
            parameter("limit", limit)
            parameter("offset", offset)
        }
        analyticsTracker.log(TAG) { "GET /apps status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not load applications" } },
                code = error.errorCode,
                httpStatus = response.status.value,
            )
        }
        return response.body<YaniDevAppsResponseDto>().response
    }

    suspend fun createDevApp(body: YaniCreateAppBodyDto): Int {
        analyticsTracker.log(TAG) { "POST /apps" }
        val response = clientProvider().post("$YANI_BASE_URL/apps") {
            expectSuccess = false
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        analyticsTracker.log(TAG) { "POST /apps status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not create application" } },
                code = error.errorCode,
                httpStatus = response.status.value,
            )
        }
        val appId = response.body<YaniCreateAppResponseDto>().response?.appId ?: 0
        if (appId <= 0) {
            throw YaniAccountException("Server returned invalid application ID")
        }
        return appId
    }

    suspend fun getDevAppById(appId: Int): YaniDevAppDetailsDto {
        analyticsTracker.log(TAG) { "GET /apps/$appId" }
        val response = clientProvider().get("$YANI_BASE_URL/apps/$appId") {
            expectSuccess = false
        }
        analyticsTracker.log(TAG) { "GET /apps/$appId status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not load application" } },
                code = error.errorCode,
                httpStatus = response.status.value,
            )
        }
        return response.body<YaniDevAppDetailsResponseDto>().response
            ?: throw YaniAccountException("Application not found")
    }

    suspend fun deleteDevApp(appId: Int): Boolean {
        analyticsTracker.log(TAG) { "DELETE /apps/$appId" }
        val response = clientProvider().delete("$YANI_BASE_URL/apps/$appId") {
            expectSuccess = false
        }
        analyticsTracker.log(TAG) { "DELETE /apps/$appId status=${response.status.value}" }
        if (!response.status.isSuccess()) {
            val error = response.toYaniError()
            throw YaniAccountException(
                message = error.error.ifBlank { error.errorTitle.ifBlank { "Could not delete application" } },
                code = error.errorCode,
                httpStatus = response.status.value,
            )
        }
        return response.body<YaniBooleanResponseDto>().response
    }

    /** Лёгкий запрос к `api.yani.tv`, чтобы HTTP-клиент получил свежие заголовки `X-Quota-*`. */
    suspend fun pingQuota() {
        clientProvider().get("$YANI_BASE_URL/profile") {
            expectSuccess = false
        }
    }

    private companion object {
        const val TAG = "YaniAccountApi"
        const val YANI_AUTHORIZATION_PREFIX = "Bearer "

        suspend fun HttpResponse.toYaniError(): YaniErrorResponseDto =
            runSuspendCatching {
                YaniApiJson.decodeFromString<YaniErrorResponseDto>(bodyAsText())
            }.getOrElse {
                YaniErrorResponseDto(error = status.description.ifBlank { "Could not sign in" })
            }
    }
}
