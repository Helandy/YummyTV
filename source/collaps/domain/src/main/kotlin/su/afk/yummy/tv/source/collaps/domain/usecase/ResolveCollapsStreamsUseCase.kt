package su.afk.yummy.tv.source.collaps.domain.usecase

import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreamsResult
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget
import su.afk.yummy.tv.source.collaps.domain.repository.CollapsRepository
import javax.inject.Inject

/** Разрешает актуальный видеопоток (DASH/HLS), качества и субтитры серии в эмбеде Collaps. */
class ResolveCollapsStreamsUseCase @Inject constructor(
    private val repository: CollapsRepository,
) {
    suspend operator fun invoke(target: CollapsTarget): CollapsStreamsResult =
        repository.resolveStreams(target)
}
