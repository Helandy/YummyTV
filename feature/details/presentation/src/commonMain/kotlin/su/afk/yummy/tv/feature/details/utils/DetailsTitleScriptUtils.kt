package su.afk.yummy.tv.feature.details.utils

import su.afk.yummy.tv.feature.details.model.TitleScript

private fun String.titleScript(): TitleScript {
    var latin = false
    var other = false
    for (char in this) {
        val code = char.code
        when {
            code in 0x3040..0x309F || // Hiragana
                code in 0x30A0..0x30FF || // Katakana
                code in 0x31F0..0x31FF || // Katakana Phonetic Extensions
                code in 0x4E00..0x9FFF || // CJK Unified Ideographs
                code in 0x3400..0x4DBF -> return TitleScript.Japanese
            code in 'A'.code..'Z'.code ||
                code in 'a'.code..'z'.code ||
                code in 0x00C0..0x024F -> latin = true
            code in 0x0400..0x04FF || code in 0x0500..0x052F -> other = true
        }
    }
    return if (latin && !other) TitleScript.English else TitleScript.Alternative
}

fun List<String>.groupTitlesByScript(): List<Pair<TitleScript, List<String>>> {
    val grouped = map { it.trim() }.filter { it.isNotEmpty() }.distinct().groupBy { it.titleScript() }
    return TitleScript.entries.mapNotNull { script -> grouped[script]?.let { script to it } }
}
