package su.afk.yummy.tv.core.network.yummy

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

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

    internal fun matchingBaseUrl(url: String): String? = baseUrls.firstOrNull { base ->
        val clean = base.trimEnd('/')
        clean.isNotEmpty() && (url.equals(clean, ignoreCase = true) || url.startsWith("$clean/", ignoreCase = true))
    }
}

/**
 * Добавляет настроенный защитный заголовок ([StaticMirrorAuthConfig.headerName] / [StaticMirrorAuthConfig.token])
 * на запросы к базовым URL статического зеркала (покрывает и JSON-запросы, и загрузку картинок в Coil) и уведомляет
 * [StaticMirrorAuthConfig.onMirrorFailure] при транспортных сбоях или 5xx/403, чтобы на текущий запуск переключиться
 * на запасное зеркало.
 */
internal class StaticMirrorAuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val matchedBase = StaticMirrorAuthConfig.matchingBaseUrl(request.url.toString())
            ?: return chain.proceed(request)

        val headerName = StaticMirrorAuthConfig.headerName?.trim().orEmpty()
        val token = StaticMirrorAuthConfig.token?.trim().orEmpty()
        val outgoing = if (headerName.isNotEmpty() && token.isNotEmpty() && request.header(headerName) == null) {
            request.newBuilder()
                .header(headerName, token)
                .build()
        } else {
            request
        }

        val response = try {
            chain.proceed(outgoing)
        } catch (e: IOException) {
            if (!chain.call().isCanceled()) {
                StaticMirrorAuthConfig.onMirrorFailure?.invoke(matchedBase)
            }
            throw e
        }

        if (response.code in 500..599 || response.code == 403) {
            StaticMirrorAuthConfig.onMirrorFailure?.invoke(matchedBase)
        }
        return response
    }
}
