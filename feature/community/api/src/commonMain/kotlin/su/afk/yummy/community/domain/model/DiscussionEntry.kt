package su.afk.yummy.community.domain.model

data class DiscussionEntry(
    val id: Int,
    val author: String,
    val authorId: Int,
    val original: String,
    val text: String,
    val likes: Int,
    val dislikes: Int,
    val vote: Int,
    val children: Int,
    val review: Boolean,
    val deleted: Boolean,
) {
    fun ownedBy(user: Int?) = !deleted && authorId > 0 && user == authorId
}
