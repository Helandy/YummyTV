package su.afk.yummy.tv.domain.posts.usecase

import su.afk.yummy.tv.domain.posts.repository.PostsRepository

/** Загружает доступные категории постов. */
class GetPostCategoriesUseCase(private val repository: PostsRepository) {
    suspend operator fun invoke() = repository.categories()
}
