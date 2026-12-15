package su.afk.yummy.tv.source.zetflix.data.source

import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.zetflix.data.utils.isZetflixSourceUrl
import su.afk.yummy.tv.source.zetflix.data.utils.parseZetflixSourceUrl
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreamsResult
import su.afk.yummy.tv.source.zetflix.domain.usecase.ResolveZetflixStreamsUseCase
import javax.inject.Inject

/** Превращает `source://zetflix/...` в HLS/MP4-поток с выбором качества. */
internal class ZetflixExtraStreamRepository @Inject constructor(
    private val resolveStreams: ResolveZetflixStreamsUseCase,
    private val messages: ZetflixMessages,
) : ExtraStreamRepository {

    override fun supports(url: String): Boolean = isZetflixSourceUrl(url)

    override suspend fun resolve(url: String): PlayerStreamResolveResult {
        val target = parseZetflixSourceUrl(url) ?: return PlayerStreamResolveResult.Failed("bad zetflix source url")
        return when (val result = resolveStreams(target)) {
            is ZetflixStreamsResult.Success -> result.streams.toStream()
            ZetflixStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is ZetflixStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }
    }

    private fun ZetflixStreams.toStream(): PlayerStreamResolveResult.Stream {
        return PlayerStreamResolveResult.Stream(
            url = url,
            headers = headers,
            qualities = qualities.takeIf { it.isNotEmpty() },
            qualityHeaders = qualities.keys.associateWith { headers },
        )
    }
}
