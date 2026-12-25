package su.afk.yummy.tv.core.network

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Применяет [timeouts] к OkHttp: соединение и чтение. */
fun OkHttpClient.Builder.applyTimeouts(timeouts: HttpTimeouts): OkHttpClient.Builder =
    connectTimeout(timeouts.connectMs, TimeUnit.MILLISECONDS)
        .readTimeout(timeouts.requestMs, TimeUnit.MILLISECONDS)
