// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.amedia.data.utils

import io.ktor.http.Url

private val VOD_FILE = Regex("""file:\s*"(https://[^"]+\.m3u8[^"]*)"""")
private val RESOLUTION = Regex("""RESOLUTION=\d+x(\d+)""")

/** Адрес мастер-плейлиста HLS (только https) из `new Playerjs({file: "…"})` на странице `aser.pro/vod/{id}`. */
internal fun parseAmediaVodFile(html: String): String? = VOD_FILE.find(html)?.groupValues?.get(1)

/** Варианты качества мастер-плейлиста: высота кадра → абсолютный адрес плейлиста (относительные пути берутся от [masterUrl]). */
internal fun parseAmediaMasterPlaylist(
    text: String,
    masterUrl: String,
): Map<Int, String> {
    val result = LinkedHashMap<Int, String>()
    val lines = text.lines().map { it.trim() }
    lines.forEachIndexed { index, line ->
        if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
        val height = RESOLUTION.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: return@forEachIndexed
        val path = lines.drop(index + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: return@forEachIndexed
        val resolved = resolveHlsUrl(masterUrl, path)
            ?.takeIf { it.startsWith("https://") } ?: return@forEachIndexed
        if (height !in result) result[height] = resolved
    }
    return result
}

private fun resolveHlsUrl(
    baseUrl: String,
    ref: String,
): String? {
    if (ref.startsWith("https://", ignoreCase = true) || ref.startsWith("http://", ignoreCase = true)) return ref
    val base = runCatching { Url(baseUrl) }.getOrNull() ?: return null
    val portPart = if (base.specifiedPort != 0) ":${base.specifiedPort}" else ""
    val origin = "${base.protocol.name}://${base.host}$portPart"
    if (ref.startsWith("//")) return "${base.protocol.name}:$ref"
    if (ref.startsWith("/")) return "$origin$ref"
    val baseDir = base.encodedPath.substringBeforeLast('/', "")
    return "$origin$baseDir/${ref.removePrefix("./")}"
}
