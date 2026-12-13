package su.afk.yummy.tv.source.collaps.data.source

import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.collaps.data.utils.isCollapsSourceUrl
import su.afk.yummy.tv.source.collaps.data.utils.parseCollapsSourceUrl
import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreams
import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreamsResult
import su.afk.yummy.tv.source.collaps.domain.usecase.ResolveCollapsStreamsUseCase
import javax.inject.Inject

/** Превращает `source://collaps/...` в DASH/HLS-поток с выбором качества и WebVTT-субтитрами. */
internal class CollapsExtraStreamRepository @Inject constructor(
    private val resolveStreams: ResolveCollapsStreamsUseCase,
    private val messages: CollapsMessages,
) : ExtraStreamRepository {

    override fun supports(url: String): Boolean = isCollapsSourceUrl(url)

    override suspend fun resolve(url: String): PlayerStreamResolveResult {
        val target = parseCollapsSourceUrl(url) ?: return PlayerStreamResolveResult.Failed("bad collaps source url")
        return when (val result = resolveStreams(target)) {
            is CollapsStreamsResult.Success -> result.streams.toStream()
            CollapsStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is CollapsStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }
    }

    private fun CollapsStreams.toStream(): PlayerStreamResolveResult.Stream {
        val subtitleTracks = subtitles.map { sub ->
            AllohaSubtitleTrack(
                label = sub.name,
                url = sub.url,
                language = sub.language,
                format = "vtt",
            )
        }
        return PlayerStreamResolveResult.Stream(
            url = url,
            headers = headers,
            qualities = qualities.takeIf { it.isNotEmpty() },
            qualityHeaders = qualities.keys.associateWith { headers },
            allohaSubtitles = subtitleTracks,
        )
    }
}
