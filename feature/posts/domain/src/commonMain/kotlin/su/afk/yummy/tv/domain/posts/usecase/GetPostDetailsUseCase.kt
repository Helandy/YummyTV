package su.afk.yummy.tv.domain.posts.usecase

import su.afk.yummy.tv.domain.posts.repository.PostsRepository

/** Загружает подробные данные выбранного поста. */
class GetPostDetailsUseCase(private val repository: PostsRepository) {
    suspend operator fun invoke(postId: Int) = repository.details(postId)
}
