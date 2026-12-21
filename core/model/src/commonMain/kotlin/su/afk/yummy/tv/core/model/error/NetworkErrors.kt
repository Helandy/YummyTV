package su.afk.yummy.tv.core.model.error

import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

private const val MAX_RETRY_AFTER_MS = 60_000L
private const val MILLIS_PER_SECOND = 1_000L

/**
 * Сетевые/оффлайн-ошибки (нет DNS, нет соединения, таймаут) — не баги приложения. Все обрывы
 * соединения (UnknownHostException, ConnectException, SocketTimeoutException и т.п.) — наследники
 * [IOException], поэтому единая проверка здесь используется и для решения "не репортить в
 * аналитику", и для решения "поставить мутацию в offline-очередь, а не откатывать".
 */
fun Throwable.isNetworkError(): Boolean = this is IOException

/**
 * Сбой, после которого мутацию стоит оставить в offline-очереди, а не откатывать: связи нет
 * ([isNetworkError]), сервер или прокси ответили 5xx/408/425/429 либо вернули не JSON (HTML
 * captive portal или страница шлюза даёт [SerializationException]). Постоянный отказ (прочие 4xx)
 * сюда не входит: повтор ничего не изменит. Дальше повторы ограничивает воркер очереди.
 */
fun Throwable.isRetryableMutationFailure(): Boolean {
    if (isNetworkError() || this is SerializationException) return true
    val status = (this as? ResponseException)?.response?.status?.value ?: return false
    return status >= 500 || status == 408 || status == 425 || status == 429
}

/** Признак ограничения частоты запросов сервером (HTTP 429). */
fun Throwable.isTooManyRequests(): Boolean =
    (this as? ResponseException)?.response?.status?.value == 429

/**
 * Пауза из заголовка `Retry-After` (в секундах) в миллисекундах, зажатая в разумный предел,
 * или `null`, если заголовка нет либо он не числовой.
 */
fun Throwable.retryAfterMillisOrNull(): Long? {
    val response = (this as? ResponseException)?.response ?: return null
    val seconds = response.headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull() ?: return null
    if (seconds <= 0L) return null
    return (seconds * MILLIS_PER_SECOND).coerceAtMost(MAX_RETRY_AFTER_MS)
}

/**
 * Стоит ли репортить исключение в аналитику ошибок.
 *
 * Отмена корутины ([CancellationException], в т.ч. обфусцированный `JobCancellationException`
 * «Job was cancelled») и сетевые/оффлайн-ошибки ([IOException]: нет DNS, обрыв соединения,
 * таймаут) — не баги приложения, а внешние обстоятельства, поэтому шумят в логах впустую.
 * Ср. политику в `ErrorHandlerImpl`.
 */
fun Throwable.isReportableError(): Boolean =
    this !is CancellationException && !isNetworkError()

/**
 * HTTP 404 от API — штатный ответ («аниме удалено/нет такого»), а не сбой приложения.
 * Его шлют отдельным событием, а не error-логом.
 */
fun Throwable.isHttpNotFound(): Boolean =
    this is ResponseException && response.status == HttpStatusCode.NotFound
