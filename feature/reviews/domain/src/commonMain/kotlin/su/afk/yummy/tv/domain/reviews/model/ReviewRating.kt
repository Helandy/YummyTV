package su.afk.yummy.tv.domain.reviews.model

data class ReviewRating(
    val average: Int?,
    val categories: List<ReviewRatingCategory>,
)
