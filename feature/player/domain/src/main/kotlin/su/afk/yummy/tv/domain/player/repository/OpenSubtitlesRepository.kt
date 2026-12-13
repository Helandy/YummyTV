package su.afk.yummy.tv.domain.player.repository

import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchResult

interface OpenSubtitlesRepository {
    suspend fun search(query: OpenSubtitlesSearchQuery): OpenSubtitlesSearchResult

    suspend fun downloadToCache(item: OpenSubtitlesItem): ExternalSubtitleTrack
}
