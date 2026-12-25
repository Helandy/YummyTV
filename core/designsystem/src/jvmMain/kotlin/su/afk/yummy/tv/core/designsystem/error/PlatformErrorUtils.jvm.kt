package su.afk.yummy.tv.core.designsystem.error

import java.io.IOException
import java.net.SocketTimeoutException

internal actual fun isIoException(error: Throwable): Boolean = error is IOException

internal actual fun isTimeoutException(error: Throwable): Boolean = error is SocketTimeoutException
