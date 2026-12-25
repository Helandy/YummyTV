package su.afk.yummy.tv.source.alloha.data.extractor

import io.ktor.http.Url

internal class AllohaMirrorPicker(
    private val isReachable: (url: String) -> Boolean,
) {
    private val verdicts = HashMap<String, Boolean>()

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
        runCatching { Url(url).host }.getOrNull()?.takeIf(String::isNotBlank) ?: url
}
