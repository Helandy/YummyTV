package su.afk.yummy.tv.external.opensubtitles.utils

/**
 * Нормализация и сопоставление кодов языков OpenSubtitles (ISO 639-1 ↔ ISO 639-2/B и T).
 *
 * Stremio OpenSubtitles v3 возвращает 3-буквенные коды (`rus`, `eng`, `ukr`, `jpn`, `pob`…),
 * а пользователь может вводить 2-буквенные (`ru`, `en`, `uk`, `ja`), 3-буквенные или несколько
 * через запятую (`ru,en`). Пустой фильтр означает «все языки».
 */
internal object OpenSubtitlesLanguageUtils {

    private val iso1ToIso2: Map<String, Set<String>> = mapOf(
        "ru" to setOf("rus", "ru"),
        "en" to setOf("eng", "en"),
        "uk" to setOf("ukr", "uk"),
        "ua" to setOf("ukr", "uk"),
        "ja" to setOf("jpn", "ja"),
        "jp" to setOf("jpn", "ja"),
        "de" to setOf("ger", "deu", "de"),
        "fr" to setOf("fre", "fra", "fr"),
        "es" to setOf("spa", "es"),
        "it" to setOf("ita", "it"),
        "pt" to setOf("por", "pob", "pt", "pt-br"),
        "pl" to setOf("pol", "pl"),
        "be" to setOf("bel", "be"),
        "kk" to setOf("kaz", "kk"),
        "tr" to setOf("tur", "tr"),
        "zh" to setOf("chi", "zho", "zht", "zhe", "zh"),
        "ko" to setOf("kor", "ko"),
        "ar" to setOf("ara", "ar"),
        "cs" to setOf("cze", "ces", "cs"),
        "nl" to setOf("dut", "nld", "nl"),
        "sv" to setOf("swe", "sv"),
        "ro" to setOf("rum", "ron", "ro"),
        "hu" to setOf("hun", "hu"),
        "el" to setOf("gre", "ell", "el"),
        "he" to setOf("heb", "he"),
        "vi" to setOf("vie", "vi"),
        "th" to setOf("tha", "th"),
        "id" to setOf("ind", "id"),
    )

    private val iso2ToIso1: Map<String, String> = buildMap {
        iso1ToIso2.forEach { (iso1, aliases) ->
            if (iso1 != "ua" && iso1 != "jp") {
                aliases.forEach { alias -> if (alias !in this) put(alias, iso1) }
            }
        }
    }

    /** Разбирает ввод пользователя (`"ru"`, `"ru, en"`, `"rus"`) в набор допустимых кодов. Пусто = все языки. */
    fun parseLanguageFilter(raw: String): Set<String> {
        val tokens = raw.split(',', ';', ' ')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty() || tokens.any { it == "*" || it == "all" }) return emptySet()
        return buildSet {
            tokens.forEach { token ->
                add(token)
                iso1ToIso2[token]?.let(::addAll)
                iso2ToIso1[token]?.let { iso1 ->
                    add(iso1)
                    iso1ToIso2[iso1]?.let(::addAll)
                }
            }
        }
    }

    /** Проверяет, подходит ли код языка дорожки под разобранный фильтр ([filter] пустой -> подходит любой). */
    fun matchesFilter(
        trackLanguage: String,
        filter: Set<String>,
    ): Boolean {
        if (filter.isEmpty()) return true
        val normalized = trackLanguage.trim().lowercase()
        if (normalized.isEmpty()) return false
        if (normalized in filter) return true
        val primary = normalized.substringBefore('-').substringBefore('_')
        return primary in filter
    }

    /** Короткий отображаемый код языка (например, `rus` -> `RU`, `eng` -> `EN`). */
    fun displayCode(raw: String): String {
        val normalized = raw.trim().lowercase()
        return (iso2ToIso1[normalized] ?: normalized).uppercase()
    }
}
