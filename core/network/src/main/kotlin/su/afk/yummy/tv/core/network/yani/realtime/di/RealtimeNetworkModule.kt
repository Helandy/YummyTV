package su.afk.yummy.tv.core.network.yani.realtime.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import su.afk.yummy.tv.core.network.yani.realtime.DefaultYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeConfig
import su.afk.yummy.tv.core.network.yani.realtime.YaniWebSocketFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface RealtimeNetworkModule {

    @Binds
    @Singleton
    fun bindYaniRealtimeClient(
        implementation: DefaultYaniRealtimeClient,
    ): YaniRealtimeClient

    companion object {
        @Provides
        @Singleton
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

        @Provides
        @Singleton
        fun provideYaniRealtimeConfig(): YaniRealtimeConfig = YaniRealtimeConfig()
    }
}
