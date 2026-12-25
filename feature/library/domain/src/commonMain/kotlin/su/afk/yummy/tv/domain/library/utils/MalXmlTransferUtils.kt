package su.afk.yummy.tv.domain.library.utils

import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ParsedExternalList

/**
 * Потоково разбирает XML-экспорт списка аниме MyAnimeList или Shikimori с отключёнными
 * внешними сущностями (защита от XXE).
 */
expect fun parseMalXmlAnimeList(xml: String): ParsedExternalList

/**
 * Формирует XML-файл в формате MyAnimeList, совместимый с импортом и на MyAnimeList, и на
 * Shikimori (`update_on_import = 1`, чтобы импортёр MAL применял все записи без ручной правки).
 */
fun formatMalXmlAnimeList(
    userName: String,
    entries: List<ExternalListEntry>,
): String {
    val watching = entries.count { it.list == UserAnimeList.WATCHING }
    val completed = entries.count { it.list == UserAnimeList.COMPLETED }
    val onHold = entries.count { it.list == UserAnimeList.POSTPONED }
    val dropped = entries.count { it.list == UserAnimeList.DROPPED }
    val planned = entries.count { it.list == UserAnimeList.PLANNED }
    val safeUserName = userName.ifBlank { "YummyTV" }.sanitizeXmlChars().escapeXmlText()

    return buildString(capacity = 512 + entries.size * 520) {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" ?>\n")
        append("<!-- Exported by YummyTV -->\n")
        append("<myanimelist>\n")
        append("  <myinfo>\n")
        append("    <user_id>0</user_id>\n")
        append("    <user_name>").append(safeUserName).append("</user_name>\n")
        append("    <user_export_type>1</user_export_type>\n")
        append("    <user_total_anime>").append(entries.size).append("</user_total_anime>\n")
        append("    <user_total_watching>").append(watching).append("</user_total_watching>\n")
        append("    <user_total_completed>").append(completed).append("</user_total_completed>\n")
        append("    <user_total_onhold>").append(onHold).append("</user_total_onhold>\n")
        append("    <user_total_dropped>").append(dropped).append("</user_total_dropped>\n")
        append("    <user_total_plantowatch>").append(planned).append("</user_total_plantowatch>\n")
        append("  </myinfo>\n")

        entries.forEach { entry ->
            val seriesType = (entry.seriesType?.takeIf { it.isNotBlank() } ?: "Unknown")
                .sanitizeXmlChars()
                .escapeXmlText()
            append("  <anime>\n")
            append("    <series_animedb_id>").append(entry.externalId).append("</series_animedb_id>\n")
            append("    <series_title>").append(entry.title.toXmlCdata()).append("</series_title>\n")
            append("    <series_type>").append(seriesType).append("</series_type>\n")
            append("    <series_episodes>").append(entry.totalEpisodes.coerceAtLeast(0)).append("</series_episodes>\n")
            append("    <my_id>0</my_id>\n")
            append("    <my_watched_episodes>")
                .append(entry.watchedEpisodes.coerceAtLeast(0))
                .append("</my_watched_episodes>\n")
            append("    <my_start_date>0000-00-00</my_start_date>\n")
            append("    <my_finish_date>0000-00-00</my_finish_date>\n")
            append("    <my_rated></my_rated>\n")
            append("    <my_score>").append(entry.score.normalizedExternalScore() ?: 0).append("</my_score>\n")
            append("    <my_storage></my_storage>\n")
            append("    <my_storage_value>0.00</my_storage_value>\n")
            append("    <my_status>").append(entry.list.toMalStatus()).append("</my_status>\n")
            append("    <shiki_status>").append(entry.list.toShikimoriStatus()).append("</shiki_status>\n")
            append("    <my_comments><![CDATA[]]></my_comments>\n")
            append("    <my_times_watched>").append(entry.rewatches.coerceAtLeast(0)).append("</my_times_watched>\n")
            append("    <my_rewatch_value></my_rewatch_value>\n")
            append("    <my_priority>LOW</my_priority>\n")
            append("    <my_tags><![CDATA[]]></my_tags>\n")
            append("    <my_rewatching>0</my_rewatching>\n")
            append("    <my_rewatching_ep>0</my_rewatching_ep>\n")
            append("    <my_discuss>1</my_discuss>\n")
            append("    <my_sns>default</my_sns>\n")
            append("    <update_on_import>1</update_on_import>\n")
            append("  </anime>\n")
        }

        append("</myanimelist>\n")
    }
}

private fun String.sanitizeXmlChars(): String = buildString(length) {
    var i = 0
    while (i < this@sanitizeXmlChars.length) {
        val c = this@sanitizeXmlChars[i]
        if (c.isHighSurrogate() && i + 1 < this@sanitizeXmlChars.length && this@sanitizeXmlChars[i + 1].isLowSurrogate()) {
            val low = this@sanitizeXmlChars[i + 1]
            val cp = 0x10000 + ((c.code - 0xD800) shl 10) + (low.code - 0xDC00)
            if (isValidXmlCodePoint(cp)) {
                append(c)
                append(low)
            }
            i += 2
        } else {
            val cp = c.code
            if (isValidXmlCodePoint(cp)) {
                append(c)
            }
            i++
        }
    }
}

private fun isValidXmlCodePoint(cp: Int): Boolean =
    cp == 0x9 ||
        cp == 0xA ||
        cp == 0xD ||
        cp in 0x20..0xD7FF ||
        cp in 0xE000..0xFFFD ||
        cp in 0x10000..0x10FFFF

private fun String.escapeXmlText(): String =
    replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

private fun String.toXmlCdata(): String {
    val clean = sanitizeXmlChars()
    return "<![CDATA[" + clean.replace("]]>", "]]]]><![CDATA[>") + "]]>"
}
