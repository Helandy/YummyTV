// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.cvh.data.source

import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.cvh.data.extractor.CvhExtractor

/**
 * Превращает `source://cvh/?...` из статического `availability` в `//ru.yummyani.me/iframeCVH.html?...`
 * и переиспользует существующий [CvhExtractor] (выбор озвучки/серии, качества MP4 и failover okcdn).
 */
internal class CvhExtraStreamRepository(
    private val extractor: CvhExtractor,
) : ExtraStreamRepository {

    override fun supports(url: String): Boolean = url.startsWith(SOURCE_SCHEME_PREFIX)

    override suspend fun resolve(url: String): PlayerStreamResolveResult {
        if (!supports(url)) return PlayerStreamResolveResult.Failed("bad cvh source url")
        val query = url.substringAfter('?', "")
        if (query.isBlank()) return PlayerStreamResolveResult.Failed("missing cvh query")
        val iframeUrl = "$IFRAME_BASE_URL?$query"
        return extractor.extract(PlayerStreamRequest(iframeUrl = iframeUrl, autoQualityLabel = ""))
    }

    internal companion object {
        const val SOURCE_SCHEME_PREFIX = "source://cvh/"
        const val IFRAME_BASE_URL = "//ru.yummyani.me/iframeCVH.html"
    }
}
