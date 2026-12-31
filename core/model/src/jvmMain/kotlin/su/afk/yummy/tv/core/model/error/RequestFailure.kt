package su.afk.yummy.tv.core.model.error

import io.ktor.client.plugins.ResponseException
import java.net.SocketTimeoutException

/** Классификация ошибок запроса без платформенных строк и навигации. */
sealed interface RequestFailure {
    data class Http(
        val code: Int,
        val url: String,
        val method: String,
    ) : RequestFailure
    data object Timeout : RequestFailure
    data object Offline : RequestFailure
    data object Other : RequestFailure
}

fun Throwable.requestFailure(): RequestFailure = when {
    this is ResponseException -> {
        val request = response.call.request
        RequestFailure.Http(response.status.value, request.url.toString(), request.method.value)
    }
    this is SocketTimeoutException -> RequestFailure.Timeout
    isNetworkError() -> RequestFailure.Offline
    else -> RequestFailure.Other
}
