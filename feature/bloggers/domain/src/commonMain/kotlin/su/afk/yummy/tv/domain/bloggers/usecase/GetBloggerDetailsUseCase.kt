package su.afk.yummy.tv.domain.bloggers.usecase

import su.afk.yummy.tv.domain.bloggers.repository.BloggerVideosRepository

/** Загружает профиль выбранного блогера. */
class GetBloggerDetailsUseCase(private val repository: BloggerVideosRepository) {
    suspend operator fun invoke(id: Int) = repository.getBlogger(id)
}
