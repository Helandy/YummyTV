package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.media3.datasource.DataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.core.utils.network.userAgentOrNull

/**
 * HTTP-источник плеера на OkHttp: в отличие от HttpURLConnection даёт HTTP/2 и переиспользует
 * TLS-соединения к CDN между сегментами и сериями. Клиент производный от общего — пул соединений
 * общий с остальным приложением. Таймауты и отдельный диспетчер задаёт [StreamingOkHttp]: OkHttpDataSource ходит
 * через enqueue, и общий лимит в 64 запроса не должен делиться с пачками загрузок картинок.
 */

class PlayerDataSourceFactory(
    okHttpClient: OkHttpClient,
    private val signals: PlayerQualitySignals,
) {
    private val playerClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .addInterceptor(DashCdnFailoverInterceptor { signals.dashRoutes.value })
            .addInterceptor(OkCdnFailoverInterceptor())
            .addInterceptor { chain ->
                // Alloha's tokens rotate during playback and differ between playlists (playlist_hash / pnc)
                // and media segments (edge_hash); only requests marked as Alloha are touched.
                // Checking REQUEST_MARKER in addition to HEADER ensures we still inject the right token
                // and count loaded bytes even if the initial WebSocket hash missed the startup timeout.
                val request = chain.request()
                val hasMarker = request.header(AllohaEdgeHash.REQUEST_MARKER) != null
                val alloha = hasMarker || request.header(AllohaEdgeHash.HEADER) != null
                val outgoing = if (alloha) {
                    val token = AllohaEdgeHash.tokenForRequest(request.url.toString())
                    request.newBuilder().apply {
                        if (hasMarker) removeHeader(AllohaEdgeHash.REQUEST_MARKER)
                        if (token != null) header(AllohaEdgeHash.HEADER, token)
                    }.build()
                } else {
                    request
                }
                val response = chain.proceed(outgoing)
                if (alloha && response.isSuccessful) {
                    response.body.contentLength().takeIf { it > 0 }?.let(AllohaEdgeHash.bytesLoaded::addAndGet)
                }
                response
            }
            .build()
    }

    private val dashClient by lazy { playerClient.newBuilder().connectionPool(ConnectionPool()).build() }

    private var currentRoutes: DashCdnRoutes? = null

    @Synchronized
    private fun streamClient(): OkHttpClient {
        val routes = signals.dashRoutes.value
        if (currentRoutes !== routes) {
            if (currentRoutes != null) dashClient.connectionPool.evictAll()
            currentRoutes = routes
        }
        return if (routes == null) playerClient else dashClient
    }

    fun create(headers: Map<String, String>): DataSource.Factory = okHttpFactory(headers)

    private fun okHttpFactory(headers: Map<String, String>): DataSource.Factory =
        OkHttpDataSource.Factory(streamClient()).apply {
            headers.userAgentOrNull()?.let(::setUserAgent)
            val requestHeaders =
                headers.filterKeys { !it.equals(HttpHeaderNames.USER_AGENT, ignoreCase = true) }
            if (requestHeaders.isNotEmpty()) setDefaultRequestProperties(requestHeaders)
        }
}
