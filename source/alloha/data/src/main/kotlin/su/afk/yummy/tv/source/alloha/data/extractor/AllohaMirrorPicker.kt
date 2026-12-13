package su.afk.yummy.tv.source.alloha.data.extractor

import java.net.URL

/**
 * Picks the first working CDN out of the mirrors Alloha lists for one quality (`"url1 or url2 or url3"`).
 *
 * Mirrors are probed in order (except the last one, which acts as the fallback if all earlier nodes
 * fail). The verdict is cached per host: a node that is down is down for every quality on it, and
 * each probe costs a request.
 *
 * @param isReachable whether the CDN serves [url] with the headers the player will use.
 */
internal class AllohaMirrorPicker(
    private val isReachable: (url: String) -> Boolean,
) {
    private val verdicts = HashMap<String, Boolean>()

    /** The mirror to play from [mirrors], which must not be empty. */
    fun pick(mirrors: List<String>): String {
        if (mirrors.size == 1) return mirrors.first()
        for (index in 0 until mirrors.lastIndex) {
            val candidate = mirrors[index]
            val works = verdicts.getOrPut(hostOf(candidate)) { isReachable(candidate) }
            if (works) return candidate
        }
        return mirrors.last()
    }

    private fun hostOf(url: String): String =
        runCatching { URL(url).host }.getOrNull()?.takeIf(String::isNotBlank) ?: url
}
