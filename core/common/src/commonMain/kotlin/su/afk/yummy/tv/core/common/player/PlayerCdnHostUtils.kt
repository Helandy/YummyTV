package su.afk.yummy.tv.core.common.player

private const val OK_CDN_HOST_SUFFIX = "okcdn.ru"

private val IPV4_HOST_REGEX = Regex("""\d{1,3}(?:\.\d{1,3}){3}""")

/** Та же ссылка на другом узле CDN. Непригодная для разбора или не-https ссылка возвращается как есть. */
fun String.withCdnHost(host: String): String {
    if (host.isBlank()) return this
    val schemeEnd = indexOf("://")
    if (schemeEnd <= 0) return this
    val scheme = substring(0, schemeEnd)
    if (!scheme.equals("https", ignoreCase = true)) return this
    val authorityStart = schemeEnd + 3
    val authorityEnd = indexOfAny(charArrayOf('/', '?', '#'), startIndex = authorityStart)
        .let { if (it < 0) length else it }
    val authority = substring(authorityStart, authorityEnd)
    if (authority.isBlank()) return this
    val userInfoEnd = authority.lastIndexOf('@')
    val hostPort = if (userInfoEnd >= 0) authority.substring(userInfoEnd + 1) else authority
    val portIndex = hostPort.lastIndexOf(':').takeIf { it >= 0 && !hostPort.endsWith(']') }
    val portSuffix = if (portIndex != null) hostPort.substring(portIndex) else ""
    val rest = substring(authorityEnd)
    return "https://$host$portSuffix$rest"
}

/** Хост ссылки, или null — разобрать не удалось. */
fun String.cdnHostOrNull(): String? {
    val schemeEnd = indexOf("://")
    if (schemeEnd <= 0) return null
    val authorityStart = schemeEnd + 3
    val authorityEnd = indexOfAny(charArrayOf('/', '?', '#'), startIndex = authorityStart)
        .let { if (it < 0) length else it }
    val authority = substring(authorityStart, authorityEnd)
    if (authority.isBlank()) return null
    val userInfoEnd = authority.lastIndexOf('@')
    val hostPort = if (userInfoEnd >= 0) authority.substring(userInfoEnd + 1) else authority
    val host = hostPort.substringBefore(':').trim()
    return host.takeIf { it.isNotEmpty() }
}

/**
 * Ведёт ли ссылка на okcdn. Проверяется именно хост: в query подписанных ссылок встречается
 * `urls=<адрес>`, поэтому поиск подстроки по всей ссылке давал бы ложные срабатывания.
 */
fun String.isOkCdnUrl(): Boolean = cdnHostOrNull()?.isOkCdnHost() == true

/** Относится ли хост к okcdn. */
fun String.isOkCdnHost(): Boolean = endsWith(OK_CDN_HOST_SUFFIX, ignoreCase = true)

/** Сырой IPv4-адрес вместо имени узла: такие адреса CDN меняет чаще, чем именованные. */
fun String.isIpv4Host(): Boolean = IPV4_HOST_REGEX.matches(this)
