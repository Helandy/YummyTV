package su.afk.yummy.tv.feature.player.ui.common.android

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

internal class DashCdnFailoverInterceptor(private val routes: () -> DashCdnRoutes?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url
        val hasAuthHeaders = request.header("Authorization") != null || request.header("Cookie") != null
        if (request.method != "GET" || !url.isHttps || hasAuthHeaders) {
            return chain.proceed(request)
        }
        val route = routes()?.match(url) ?: return chain.proceed(request)
        val ordered = route.orderedHosts()
        for ((index, host) in ordered.withIndex()) {
            val next = request.newBuilder().url(url.newBuilder().host(host).build()).build()
            if (index == ordered.lastIndex) return chain.proceed(next)
            try {
                val response = chain.withConnectTimeout(2500, TimeUnit.MILLISECONDS)
                    .proceed(next)
                if (response.code !in RETRY_CODES || chain.call().isCanceled()) return response
                response.close()
            } catch (error: IOException) {
                if (chain.call().isCanceled() || Thread.currentThread().isInterrupted) throw error
            }
            route.markFailed(host)
        }
        error("Missing DASH CDN")
    }

    private companion object {
        private val RETRY_CODES = setOf(403, 404, 408, 429, 500, 502, 503, 504)
    }
}
