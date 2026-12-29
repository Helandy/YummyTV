package su.afk.yummy.tv.feature.player.utils

import su.afk.yummy.tv.core.model.error.isNetworkError

private val NETWORK_ERROR_TYPE_PREFIXES = listOf(
    "ConnectException",
    "UnknownHostException",
    "SocketTimeoutException",
    "SocketException",
    "NoRouteToHostException",
    "SSLException",
    "SSLHandshakeException",
    "ConnectTimeoutException",
    "HttpRequestTimeoutException",
    "UnresolvedAddressException",
    "EOFException",
)

private val NETWORK_ERROR_MESSAGE_MARKERS = listOf(
    "timeout has expired",
    "timed out",
    "unable to resolve host",
    "failed to connect",
    "connection reset",
    "connection refused",
    "unexpected end of stream",
    "required settings preface not received",
    "stream was reset",
    // TLS-сбои из-за хранилища сертификатов, часов устройства или DPI/подмены трафика: экстракторы
    // сворачивают исключение в строку, поэтому префикс типа не всегда в начале (`Alloha: session was not opened (SSL…`).
    "trust anchor for certification path",
    "unacceptable certificate",
    "certpathvalidatorexception",
    "sslhandshakeexception",
    "sslpeerunverifiedexception",
    "unable to parse tls packet header",
    // Кэшированный провал запасного DNS из BlockedHostDns (системный DNS не ответил + DoH недоступен).
    "запасной dns недоступен",
)

// Временные 5xx-ошибки внешних балансеров и CDN (включая Cloudflare 520..526) — не баги приложения.
private val UPSTREAM_SERVER_ERROR_REGEX = Regex("""\bHTTP\s+5(?:0[0-4]|2[0-6])\b""", RegexOption.IGNORE_CASE)

/**
 * Сбой резолва потока вызван сетью пользователя или временной недоступностью внешнего сервера (5xx),
 * а не багом приложения. Экстракторы кладут исключение в [Throwable] только иногда; чаще оно уже
 * свёрнуто в строку вида `"ConnectException: Failed to connect to host"` или обёрнуто в скобки
 * (`"Alloha: session was not opened (UnknownHostException: ...)"`), поэтому проверяем и тип, и сообщение.
 */
fun isNetworkResolveFailure(throwable: Throwable?, message: String?): Boolean =
    throwable?.isNetworkError() == true ||
        message?.trimStart()?.let { text ->
            NETWORK_ERROR_TYPE_PREFIXES.any { prefix ->
                text.startsWith("$prefix:") ||
                    text == prefix ||
                    text.contains("($prefix:") ||
                    text.contains("($prefix)") ||
                    text.contains("($prefix,") ||
                    text.contains(" $prefix:") ||
                    text.contains(" $prefix)") ||
                    text.contains(" $prefix,")
            } ||
                NETWORK_ERROR_MESSAGE_MARKERS.any { text.contains(it, ignoreCase = true) } ||
                UPSTREAM_SERVER_ERROR_REGEX.containsMatchIn(text)
        } == true
