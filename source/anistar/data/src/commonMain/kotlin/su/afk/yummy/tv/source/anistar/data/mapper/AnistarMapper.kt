package su.afk.yummy.tv.source.anistar.data.mapper

import su.afk.yummy.tv.source.anistar.domain.model.AnistarEpisode
import su.afk.yummy.tv.source.anistar.domain.model.AnistarTitle
import su.afk.yummy.tv.source.availability.domain.model.SourceAvailability

internal object AnistarMapper {
    private val MIRROR_ORIGIN = Regex("""^(https://[^/?#]+)/""")

    /**
     * `null`, если ответ не годится для воспроизведения: нет положительного id новости или передан некорректный (не https) адрес.
     * Пустой `url` допустим (в статических снапшотах S3 домен зеркала не хранится — актуальное зеркало берётся отдельно из `availability/mirrors.json`).
     */
    fun toTitle(availability: SourceAvailability): AnistarTitle? {
        val newsId = availability.key.toLongOrNull()?.takeIf { it > 0 } ?: return null
        val trimmedUrl = availability.url.trim()
        val mirror = if (trimmedUrl.isEmpty()) {
            ""
        } else {
            MIRROR_ORIGIN.find(trimmedUrl)?.groupValues?.get(1) ?: return null
        }
        val episodes = availability.variants.firstOrNull()?.episodes.orEmpty().filter {
            it.number > 0
        }.map { AnistarEpisode(it.number) }
        return AnistarTitle(newsId, mirror, episodes)
    }
}
