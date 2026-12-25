package su.afk.yummy.tv.core.network.yummy

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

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
