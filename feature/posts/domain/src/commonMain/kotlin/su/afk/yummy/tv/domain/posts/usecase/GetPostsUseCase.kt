package su.afk.yummy.tv.domain.posts.usecase

import su.afk.yummy.tv.domain.posts.repository.PostsRepository

/** Загружает страницу постов для выбранной категории и сортировки. */
class GetPostsUseCase(private val repository: PostsRepository) {
    suspend operator fun invoke(
        category: String?,
        sort: String,
        limit: Int,
        skip: Int,
        forceRefresh: Boolean = false,
    ) = repository.posts(category, sort, limit, skip, forceRefresh)
}
