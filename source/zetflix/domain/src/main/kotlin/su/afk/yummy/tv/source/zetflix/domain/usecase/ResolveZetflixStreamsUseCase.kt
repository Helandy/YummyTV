package su.afk.yummy.tv.source.zetflix.domain.usecase

import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreamsResult
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget
import su.afk.yummy.tv.source.zetflix.domain.repository.ZetflixRepository
import javax.inject.Inject

/** Разрешает актуальный видеопоток (HLS/MP4), качества серии в эмбеде Zetflix. */
class ResolveZetflixStreamsUseCase @Inject constructor(
    private val repository: ZetflixRepository,
) {
    suspend operator fun invoke(target: ZetflixTarget): ZetflixStreamsResult =
        repository.resolveStreams(target)
}
