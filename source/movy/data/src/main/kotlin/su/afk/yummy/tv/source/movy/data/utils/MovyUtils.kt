package su.afk.yummy.tv.source.movy.data.utils

internal val movyHeaders = mapOf("Origin" to "https://www.vidy.st", "Referer" to "https://www.vidy.st/")

private val episodePattern = Regex("""source://movy/([a-zA-Z0-9_-]+)/([1-9][0-9]{0,5})/(sub|dub)""")

internal fun String.movyEndpoint(): String? {
    val (slug, episode, kind) = episodePattern.matchEntire(this)?.destructured ?: return null
    return "https://api.wecollege.net/anikoto/sources-id?providerId=$slug&episodeId=$episode&dub=${kind == "dub"}"
}
