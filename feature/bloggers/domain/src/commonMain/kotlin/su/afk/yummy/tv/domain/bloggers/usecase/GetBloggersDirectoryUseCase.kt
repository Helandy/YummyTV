package su.afk.yummy.tv.domain.bloggers.usecase

import su.afk.yummy.tv.domain.bloggers.repository.BloggerVideosRepository

/** Загружает справочник доступных блогеров и категорий. */
class GetBloggersDirectoryUseCase(private val repository: BloggerVideosRepository) {
    suspend operator fun invoke() = repository.getDirectory()
}
