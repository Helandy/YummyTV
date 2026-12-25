package su.afk.yummy.tv.core.designsystem.error

internal actual fun isIoException(error: Throwable): Boolean =
    error::class.simpleName?.contains("IOException", ignoreCase = true) == true ||
        error::class.simpleName?.contains("DarwinHttpRequestException", ignoreCase = true) == true

internal actual fun isTimeoutException(error: Throwable): Boolean =
    error::class.simpleName?.contains("Timeout", ignoreCase = true) == true
