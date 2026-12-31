package su.afk.yummy.tv.source.mikai.data.source

import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.ashdi.domain.model.AshdiStreams
import su.afk.yummy.tv.source.ashdi.domain.model.AshdiStreamsResult
import su.afk.yummy.tv.source.ashdi.domain.usecase.ResolveAshdiStreamsUseCase
import su.afk.yummy.tv.source.fenix.domain.model.FenixStreamsResult
import su.afk.yummy.tv.source.fenix.domain.usecase.ResolveFenixStreamsUseCase
import su.afk.yummy.tv.source.mikai.data.utils.isMikaiSourceUrl
import su.afk.yummy.tv.source.mikai.data.utils.mikaiAshdiPageUrl
import su.afk.yummy.tv.source.mikai.data.utils.mikaiFenixPageUrl
import su.afk.yummy.tv.source.mikai.data.utils.mikaiMoonPageUrl
import su.afk.yummy.tv.source.mikai.data.utils.parseMikaiFenixSourceUrl
import su.afk.yummy.tv.source.mikai.data.utils.parseMikaiMoonSourceUrl
import su.afk.yummy.tv.source.mikai.data.utils.parseMikaiSourceUrl
import su.afk.yummy.tv.source.moon.domain.model.MoonStreamsResult
import su.afk.yummy.tv.source.moon.domain.usecase.ResolveMoonStreamsUseCase

/**
 * Превращает `source://mikai/moon/{id}` в поток Moon (общий разбор `:source:moon`: расшифровка скрипта страницы, заголовки потока), `source://mikai/ashdi/{id}` в HLS-поток Ashdi, а `source://mikai/fenix/{токен}` — в HLS-мастер Fenix с токеном
 * доступа. Заголовков плееру не нужно. Мастер Ashdi разобран на варианты: отдаётся карта качеств по возрастанию (лучшее по
 * умолчанию — последнее), иначе мастер играет адаптивно («Авто»). У Fenix звук отдельной дорожкой мастера, он всегда адаптивный.
 */
internal class MikaiExtraStreamRepository(
    private val resolveStreams: ResolveAshdiStreamsUseCase,
    private val resolveFenixStreams: ResolveFenixStreamsUseCase,
    private val resolveMoonStreams: ResolveMoonStreamsUseCase,
    private val messages: MikaiMessages,
) : ExtraStreamRepository {

    override fun supports(url: String): Boolean = isMikaiSourceUrl(url)

    override suspend fun resolve(url: String): PlayerStreamResolveResult =
        parseMikaiFenixSourceUrl(url)?.let { resolveFenix(it) }
            ?: parseMikaiMoonSourceUrl(url)?.let { resolveMoon(it) }
            ?: parseMikaiSourceUrl(url)?.let { resolveAshdi(it) }
            ?: PlayerStreamResolveResult.Failed("bad source url")

    private suspend fun resolveAshdi(vodId: String): PlayerStreamResolveResult =
        when (val result = resolveStreams(mikaiAshdiPageUrl(vodId))) {
            is AshdiStreamsResult.Success -> result.streams.toStream()
            AshdiStreamsResult.RegionBlocked -> PlayerStreamResolveResult.Unavailable(messages.regionBlocked)
            AshdiStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is AshdiStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }

    private suspend fun resolveMoon(id: String): PlayerStreamResolveResult =
        when (val result = resolveMoonStreams(mikaiMoonPageUrl(id))) {
            is MoonStreamsResult.Success -> PlayerStreamResolveResult.Stream(
                url = result.streams.url,
                headers = result.streams.headers,
                qualities = result.streams.qualities?.let { LinkedHashMap(it) },
            )

            MoonStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is MoonStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }

    private suspend fun resolveFenix(token: String): PlayerStreamResolveResult =
        when (val result = resolveFenixStreams(mikaiFenixPageUrl(token))) {
            is FenixStreamsResult.Success -> PlayerStreamResolveResult.Stream(url = result.streams.masterUrl)
            FenixStreamsResult.NotFound -> PlayerStreamResolveResult.Unavailable(messages.notFound)
            is FenixStreamsResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }

    private fun AshdiStreams.toStream(): PlayerStreamResolveResult.Stream {
        if (qualities.isEmpty()) return PlayerStreamResolveResult.Stream(url = masterUrl)
        // Конвенция плеера: карта идёт по возрастанию качества, последнее считается лучшим.
        return PlayerStreamResolveResult.Stream(url = qualities.values.last(), qualities = LinkedHashMap(qualities))
    }
}
