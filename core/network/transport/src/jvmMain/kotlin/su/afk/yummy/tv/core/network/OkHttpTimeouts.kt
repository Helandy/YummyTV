package su.afk.yummy.tv.core.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Применяет [timeouts] к OkHttp: соединение и чтение. */
fun OkHttpClient.Builder.applyTimeouts(timeouts: HttpTimeouts): OkHttpClient.Builder =
    connectTimeout(timeouts.connectMs, TimeUnit.MILLISECONDS)
        .readTimeout(timeouts.requestMs, TimeUnit.MILLISECONDS)
