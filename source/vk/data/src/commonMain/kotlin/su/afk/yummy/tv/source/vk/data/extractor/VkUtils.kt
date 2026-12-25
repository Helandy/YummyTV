// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.vk.data.extractor

import su.afk.yummy.tv.feature.player.extractor.common.decodeCharset

private const val VK_PAGE_CHARSET = "windows-1251"
private val VK_MESSAGE_PATTERN = Regex(
    """id="video_ext_msg"[^>]*>(.*?)</div>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
)
private val VK_ACCESS_DENIED_PATTERN = Regex(""""error_code"\s*:\s*204\b""")
private val VK_API_UNAVAILABLE_ERROR_PATTERN = Regex(""""error_code"\s*:\s*(?:15|200|204|801)\b""")
private val VK_API_EMPTY_ITEMS_PATTERN = Regex(""""items"\s*:\s*\[\s*]""")
private val VK_WEB_TOKEN_PATTERN = Regex(""""access_token"\s*:\s*"([^"]+)"""")
private val VK_API_DOMAIN_PATTERN = Regex(""""apiDomain"\s*:\s*"([A-Za-z0-9.-]+)"""")
private val HTML_TAG_PATTERN = Regex("<[^>]+>")
private val WHITESPACE_PATTERN = Regex("\\s+")
private const val DEFAULT_VK_API_DOMAIN = "api.vk.com"

/** Анонимный токен и домен API из новой SPA-страницы `video_ext.php` (`window.vk.webToken`). */
internal data class VkSpaWebToken(
    val accessToken: String,
    val apiDomain: String,
)

/** Фрагмент текста VK, по которому сообщение распознаётся как «видеофайл не найден». */
private const val VK_NOT_FOUND_FRAGMENT = "не найден"

/**
 * Достаёт текст сообщения VK из страницы `video_ext.php`, которая приходит в windows-1251.
 * Клиент декодирует тело как UTF-8, поэтому русский текст читается только из сырых байтов.
 */
internal fun ByteArray.vkUnavailableMessage(): String? =
    VK_MESSAGE_PATTERN.find(decodeCharset(VK_PAGE_CHARSET))
        ?.groupValues
        ?.get(1)
        ?.replace(HTML_TAG_PATTERN, " ")
        ?.replace(WHITESPACE_PATTERN, " ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

/** VK сообщает, что видеофайла нет (удалён или никогда не существовал). */
internal fun String.isVkVideoNotFoundMessage(): Boolean =
    contains(VK_NOT_FOUND_FRAGMENT, ignoreCase = true)

/**
 * Новая страница `video_ext.php` (SPA) не кладёт ссылки в HTML, а ошибки доступа отдаёт в `apiPrefetchCache`
 * как `{"error_code":204,"error_msg":"Access denied"}`: видео закрыто для анонимного зрителя (приватное,
 * только для подписчиков и т. п.). Это состояние контента, а не сбой разбора страницы.
 */
internal fun String.isVkAccessDenied(): Boolean = VK_ACCESS_DENIED_PATTERN.containsMatchIn(this)

/**
 * Новая SPA-страница `video_ext.php` (`frontend.spa_embed_disable_get_embed_prefetch`) не кладёт
 * ссылки на потоки в HTML, а отдаёт анонимный `window.vk.webToken.access_token`, с которым плеер
 * запрашивает `video.get` у `api.vk.com`.
 */
internal fun String.vkSpaWebToken(): VkSpaWebToken? {
    val token = VK_WEB_TOKEN_PATTERN.find(this)?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: return null
    val rawDomain = VK_API_DOMAIN_PATTERN.find(this)?.groupValues?.get(1)?.lowercase()
    val domain = rawDomain
        ?.takeIf { it.endsWith(".vk.com") || it.endsWith(".vk.ru") }
        ?: DEFAULT_VK_API_DOMAIN
    return VkSpaWebToken(accessToken = token, apiDomain = domain)
}

/** Ответ `video.get` сообщает, что видео удалено или закрыто для анонимного просмотра. */
internal fun String.isVkApiVideoUnavailable(): Boolean =
    VK_API_UNAVAILABLE_ERROR_PATTERN.containsMatchIn(this) ||
        VK_API_EMPTY_ITEMS_PATTERN.containsMatchIn(this)
