package su.afk.yummy.tv.core.designsystem.error

internal expect fun isIoException(error: Throwable): Boolean

internal expect fun isTimeoutException(error: Throwable): Boolean
