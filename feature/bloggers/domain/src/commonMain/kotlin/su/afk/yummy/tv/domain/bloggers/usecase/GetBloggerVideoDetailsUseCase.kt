package su.afk.yummy.tv.domain.bloggers.usecase

import su.afk.yummy.tv.domain.bloggers.repository.BloggerVideosRepository

/** Загружает подробные данные выбранного видео блогера. */
class GetBloggerVideoDetailsUseCase(private val repository: BloggerVideosRepository) {
    suspend operator fun invoke(id: Int) = repository.getVideo(id)
}
