package su.afk.yummy.tv.source.anime4k.data.source

import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.flag.Anime4kFeatureGate
import su.afk.yummy.tv.source.anime4k.data.utils.isAnime4kSourceUrl
import su.afk.yummy.tv.source.anime4k.data.utils.parseAnime4kSourceUrl
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kStreams
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kStreamsResult
import su.afk.yummy.tv.source.anime4k.domain.usecase.ResolveAnime4kStreamsUseCase
import kotlin.concurrent.Volatile

/**
 * Превращает `source://anime4k/…` в прямой поток. Вызывается при каждом открытии плеера; повторный вход и смена
 * качества в течение [REUSE_WINDOW_MS] используют уже выданный поток и не тратят лимит сервера на выдачу ссылок.
 */
internal class Anime4kExtraStreamRepository(
    private val resolveStreams: ResolveAnime4kStreamsUseCase,
    private val featureGate: Anime4kFeatureGate,
    private val messages: Anime4kMessages,
) : ExtraStreamRepository {

    private data class Granted(
        val url: String,
        val result: PlayerStreamResolveResult.Stream,
        val atMs: Long,
    )

    @Volatile
    private var last: Granted? = null

    override fun supports(url: String): Boolean = isAnime4kSourceUrl(url) && featureGate.isEnabled()

    override suspend fun resolve(url: String): PlayerStreamResolveResult {
        val now = currentEpochMillis()
        last?.takeIf { it.url == url && now - it.atMs < REUSE_WINDOW_MS }?.let { return it.result }

        val target = parseAnime4kSourceUrl(url) ?: return PlayerStreamResolveResult.Failed("bad source url")
        return when (val result = resolveStreams(target)) {
            is Anime4kStreamsResult.Success -> result.streams.toStream().also {
                last = Granted(url, it, currentEpochMillis())
            }

            Anime4kStreamsResult.RateLimited -> PlayerStreamResolveResult.Unavailable(messages.rateLimited)
            Anime4kStreamsResult.Rejected -> PlayerStreamResolveResult.Failed("request rejected")
            Anime4kStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is Anime4kStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }
    }

    private fun Anime4kStreams.toStream(): PlayerStreamResolveResult.Stream {
        val headers = mapOf("Referer" to referer)
        // Конвенция плеера (как у Kodik и Aksor): карта идёт по возрастанию качества, последнее считается лучшим.
        val ascending = files.sortedBy { it.quality }
        val qualities = LinkedHashMap<String, String>()
        ascending.forEach { qualities["${it.quality}p"] = it.url }
        return PlayerStreamResolveResult.Stream(
            url = ascending.last().url,
            headers = headers,
            qualities = qualities,
        )
    }

    private companion object {
        const val REUSE_WINDOW_MS = 60_000L
    }
}
