package su.afk.yummy.tv.core.utils.network

/**
 * User-Agent приложения для запросов к балансерам и их CDN (кроме Alloha, у которой свой отпечаток
 * сессии). Источник значения — настройка пользователя; потребители читают [userAgent] в момент
 * запроса, а не кэшируют строку.
 */
interface BrowserUserAgentProvider {
    val userAgent: String
}
