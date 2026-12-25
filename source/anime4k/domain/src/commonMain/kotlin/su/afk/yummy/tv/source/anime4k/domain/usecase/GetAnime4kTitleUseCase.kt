package su.afk.yummy.tv.source.anime4k.domain.usecase

import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kLookup
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kTitle
import su.afk.yummy.tv.source.anime4k.domain.repository.Anime4kRepository

/** Спрашивает сервер, есть ли у тайтла 4K-озвучки, и возвращает серии и названия озвучек без ссылок. */
class GetAnime4kTitleUseCase(
    private val repository: Anime4kRepository,
) {
    suspend operator fun invoke(lookup: Anime4kLookup): Anime4kTitle? = repository.getTitle(lookup)
}
