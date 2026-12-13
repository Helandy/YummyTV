package su.afk.yummy.tv.source.collaps.domain.repository

import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreamsResult
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget

interface CollapsRepository {
    suspend fun resolveStreams(target: CollapsTarget): CollapsStreamsResult
}
