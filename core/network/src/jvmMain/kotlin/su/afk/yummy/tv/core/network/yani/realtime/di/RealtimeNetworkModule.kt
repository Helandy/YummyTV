package su.afk.yummy.tv.core.network.yani.realtime.di

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import su.afk.yummy.tv.core.network.yani.realtime.DefaultYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeConfig
import su.afk.yummy.tv.core.network.yani.realtime.YaniWebSocketFactory
import java.util.concurrent.TimeUnit

internal interface RealtimeNetworkModule {

    companion object {

        fun desktopSocketFactory(): YaniWebSocketFactory =
            provideYaniWebSocketFactory(OkHttpClient.Builder().followRedirects(false).build())

        fun provideYaniWebSocketFactory(okHttpClient: OkHttpClient): YaniWebSocketFactory {
            val wsClient = okHttpClient.newBuilder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build()
            return YaniWebSocketFactory { host, lang, token, listener ->
                val url = HttpUrl.Builder()
                    .scheme("https")
                    .host(host)
                    .addPathSegment("socket")
                    .addQueryParameter("accept", "application/json")
                    .addQueryParameter("lang", lang)
                    .addQueryParameter("token", token)
                    .build()
                    .toString()
                    .replaceFirst("https://", "wss://")
                wsClient.newWebSocket(Request.Builder().url(url).build(), listener)
            }
        }

        fun provideYaniRealtimeConfig(): YaniRealtimeConfig = YaniRealtimeConfig()
    }
}
