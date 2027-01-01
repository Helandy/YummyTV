package su.afk.yummy.tv.data.details.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class YaniAnimeDetailsDto(val response: YaniAnimeResponseDto = YaniAnimeResponseDto())

@Serializable
data class YaniAnimeResponseDto(
    @SerialName("anime_id") val animeId: Int? = null,
    @SerialName("anime_url") val animeUrl: String = "",
    val title: String = "",
    val description: String = "",
    val poster: YaniAnimePosterDto? = null,
    val rating: YaniAnimeRatingDto = YaniAnimeRatingDto(),
    val genres: List<YaniNamedDto> = emptyList(),
    val year: Int? = null,
    @SerialName("min_age") val minAge: YaniAgeRatingDto? = null,
    val views: Int? = null,
    val season: Int? = null,
    @SerialName("anime_status") val animeStatus: YaniAliasTitleDto? = null,
    val type: YaniAnimeTypeDto? = null,
    val episodes: YaniEpisodesDto? = null,
    @SerialName("other_titles") val otherTitles: List<String> = emptyList(),
    val creators: List<YaniNamedDto> = emptyList(),
    val studios: List<YaniNamedDto> = emptyList(),
    @SerialName("viewing_order") val viewingOrder: List<YaniViewingOrderItemDto> = emptyList(),
    @SerialName("random_screenshots") val randomScreenshots: List<YaniScreenshotDto> = emptyList(),
    val user: YaniAnimeUserDto? = null,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("comments_count") val commentsCount: Int = 0,
    @SerialName("parent_comments_count") val parentCommentsCount: Int = 0,
    @SerialName("posts_count") val postsCount: Int = 0,
    @SerialName("lists_count") val listsCount: Int = 0,
    @SerialName("trailers_count") val trailersCount: Int = 0,
    @SerialName("partner_videos_count") val partnerVideosCount: Int = 0,
    @SerialName("remote_ids") val remoteIds: YaniRemoteIdsDto? = null,
    val translations: Map<String, YaniAnimeTranslationDto>? = null,
)

@Serializable
data class YaniAnimeTranslationDto(
    val title: String? = null,
    val description: String? = null,
    val statusTitle: String? = null,
    val typeName: String? = null,
    val typeShortname: String? = null,
    val minAgeTitleLong: String? = null,
    val genres: Map<String, String> = emptyMap(),
    val viewingOrder: Map<String, YaniViewingOrderTranslationDto> = emptyMap(),
)

@Serializable
data class YaniViewingOrderTranslationDto(
    val title: String? = null,
    val typeName: String? = null,
    val typeShortname: String? = null,
    val statusTitle: String? = null,
)

@Serializable
data class YaniRemoteIdsDto(
    @SerialName("kp_id") val kinopoiskId: Int? = null,
    @SerialName("shikimori_id") val shikimoriId: Int? = null,
    @SerialName("myanimelist_id") val myAnimeListId: Int? = null,
)

@Serializable
data class YaniAnimePosterDto(
    val small: String? = null,
    val medium: String? = null,
    val big: String? = null,
    val fullsize: String? = null,
    val mega: String? = null,
)

@Serializable
data class YaniAnimeRatingDto(
    val average: Double? = null,
    val counters: Int? = null,
    @SerialName("kp_rating") val kinopoisk: Double? = null,
    @SerialName("shikimori_rating") val shikimori: Double? = null,
    @SerialName("myanimelist_rating") val myAnimeList: Double? = null,
)

@Serializable
data class YaniAnimeUserDto(val rating: Double? = null)

@Serializable
data class YaniNamedDto(
    val id: Int? = null,
    val title: String = "",
    val url: String? = null,
    val alias: String? = null,
)

@Serializable
data class YaniStudioDetailsDto(val response: YaniStudioResponseDto = YaniStudioResponseDto())

@Serializable
data class YaniStudioResponseDto(
    val id: Int? = null,
    val title: String = "",
    val url: String = "",
)

@Serializable
data class YaniDirectorDetailsDto(val response: YaniDirectorResponseDto = YaniDirectorResponseDto())

@Serializable
data class YaniDirectorResponseDto(
    val id: Int? = null,
    val title: String = "",
    @SerialName("title_jp") val japaneseTitle: String = "",
)

@Serializable
data class YaniGenreDetailsDto(val response: YaniGenreResponseDto = YaniGenreResponseDto())

@Serializable
data class YaniGenreResponseDto(
    val id: Int? = null,
    val title: String = "",
    val alias: String = "",
    val url: String = "",
    val description: String = "",
    @SerialName("sub_genres") val subGenres: List<YaniNamedDto> = emptyList(),
)

@Serializable
data class YaniRelatedAnimeResponseDto(val response: List<YaniRelatedAnimeDto> = emptyList())

@Serializable
data class YaniRelatedAnimeDto(
    @SerialName("anime_id") val animeId: Int? = null,
    val title: String = "",
    val poster: YaniAnimePosterDto? = null,
    val rating: YaniAnimeRatingDto = YaniAnimeRatingDto(),
    val year: Int? = null,
)

@Serializable
data class YaniAgeRatingDto(
    val value: Int? = null,
    val title: String? = null,
    @SerialName("title_long") val titleLong: String? = null,
)

@Serializable
data class YaniAliasTitleDto(
    val title: String? = null,
    val alias: String? = null,
)

@Serializable
data class YaniAnimeTypeDto(
    val name: String? = null,
    val shortname: String? = null,
    val value: Int? = null,
    val alias: String? = null,
)

@Serializable
data class YaniEpisodesDto(
    val count: Int? = null,
    val aired: Int? = null,
    @SerialName("next_date") val nextDate: Long? = null,
    @SerialName("prev_date") val prevDate: Long? = null,
)

@Serializable
data class YaniViewingOrderItemDto(
    @SerialName("anime_id") val animeId: Int? = null,
    val title: String = "",
    val data: YaniViewingOrderDataDto? = null,
    val type: YaniAnimeTypeDto? = null,
    val poster: YaniAnimePosterDto? = null,
    val year: Int? = null,
    val rating: Double? = null,
)

@Serializable
data class YaniViewingOrderDataDto(val text: String? = null)

@Serializable
data class YaniScreenshotDto(
    val id: Int? = null,
    val episode: String? = null,
    val sizes: YaniScreenshotSizesDto = YaniScreenshotSizesDto(),
)

@Serializable
data class YaniScreenshotSizesDto(
    val small: String? = null,
    val full: String? = null,
)

@Serializable
data class YaniAnimeVideosDto(val response: List<YaniAnimeVideoDto> = emptyList())

@Serializable
data class YaniAnimeVideoDto(
    @SerialName("video_id") val videoId: Int = 0,
    val data: YaniVideoDataDto = YaniVideoDataDto(),
    val number: String = "",
    @SerialName("iframe_url") val iframeUrl: String = "",
    val duration: Int? = null,
    val views: Int? = null,
    val watched: YaniVideoWatchedDto? = null,
    /** Приходит только авторизованному пользователю: подписан ли он на эту озвучку и балансер. */
    val subscribed: Boolean = false,
    val skips: YaniVideoSkipsDto? = null,
)

@Serializable
data class YaniVideoWatchedDto(
    @SerialName("end_time") val endTime: Int? = null,
    val date: Long? = null,
)

@Serializable
data class YaniVideoDataDto(
    val player: String = "",
    val dubbing: String = "",
    @SerialName("player_id") val playerId: Int? = null,
)

@Serializable
data class YaniVideoSkipsDto(
    val opening: JsonElement? = null,
    val ending: JsonElement? = null,
)

@Serializable
data class YaniRecommendationsDto(val response: List<YaniRecommendationItemDto> = emptyList())

@Serializable
data class YaniRecommendationItemDto(
    @SerialName("anime_id") val animeId: Int? = null,
    val title: String = "",
    val poster: YaniAnimePosterDto? = null,
    val rating: YaniAnimeRatingDto = YaniAnimeRatingDto(),
    val type: YaniAnimeTypeDto? = null,
    val year: Int? = null,
    val likes: YaniRecommendationVoteDto = YaniRecommendationVoteDto(),
)

@Serializable
data class YaniRecommendationVoteDto(
    val likes: Int = 0,
    val dislikes: Int = 0,
    val vote: Int = 0,
)

@Serializable
data class YaniRecommendationVoteBodyDto(val action: Int)

@Serializable
data class YaniRecommendationVoteResponseDto(val response: YaniRecommendationVoteDto = YaniRecommendationVoteDto())

@Serializable
data class YaniRecommendationMutationResponseDto(val response: Boolean = false)

@Serializable
data class YaniTrailersResponseDto(val response: List<YaniTrailerDto> = emptyList())

@Serializable
data class YaniTrailerDto(@SerialName("iframe_url") val iframeUrl: String = "")
