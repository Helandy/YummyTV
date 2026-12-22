package su.afk.yummy.tv.core.network.yummy

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Рантайм-конфигурация опционального защитного заголовка и отслеживания сбоев для статического S3/R2-зеркала.
 * Имя заголовка и токен задаются локально через `local.properties` и заполняются модулем `:external:s3mirror`
 * при старте и при обновлении Varioqub.
 */
object StaticMirrorAuthConfig {
    @Volatile
    var baseUrls: List<String> = emptyList()

    @Volatile
    var headerName: String? = null

    @Volatile
    var token: String? = null

    /** Колбэк для понижения недоступного базового URL в рамках текущего запуска приложения. */
    @Volatile
    var onMirrorFailure: ((baseUrl: String) -> Unit)? = null

    /** Совпадает ли хост с одним из настроенных базовых URL статического зеркала. */
    fun isMirrorHost(host: String): Boolean {
        return host.isNotBlank() && baseUrls.any { base ->
            base.toHttpUrlOrNull()?.host?.equals(host, ignoreCase = true) == true
        }
    }

    fun matchingBaseUrl(url: String): String? = baseUrls.firstOrNull { base ->
        val clean = base.trimEnd('/')
        clean.isNotEmpty() && (url.equals(clean, ignoreCase = true) || url.startsWith("$clean/", ignoreCase = true))
    }
}
