package su.afk.yummy.tv.source.zetflix.domain.repository

import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreamsResult
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget

interface ZetflixRepository {
    suspend fun resolveStreams(target: ZetflixTarget): ZetflixStreamsResult
}
