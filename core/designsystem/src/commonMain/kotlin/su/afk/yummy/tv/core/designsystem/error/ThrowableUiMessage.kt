package su.afk.yummy.tv.core.designsystem.error

import androidx.compose.runtime.Composable
import io.ktor.client.plugins.ResponseException
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.error_msg_generic
import su.afk.yummy.tv.core.designsystem.ui.resources.error_msg_http
import su.afk.yummy.tv.core.designsystem.ui.resources.error_msg_no_connection
import su.afk.yummy.tv.core.designsystem.ui.resources.error_msg_timeout

/**
 * Текст ошибки загрузки для UI: сетевые сбои — локализованным сообщением,
 * а исходный текст второй строкой, чтобы было видно, с каким хостом проблема.
 */
@Composable
fun Throwable.uiMessage(): String = when {
    isTimeoutException(this) -> withCause(stringResource(Res.string.error_msg_timeout))
    isIoException(this) -> withCause(stringResource(Res.string.error_msg_no_connection))
    this is ResponseException -> stringResource(
        Res.string.error_msg_http,
        response.status.value,
        response.call.request.url.host,
    )
    else -> message?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.error_msg_generic)
}

private fun Throwable.withCause(text: String): String =
    message?.takeIf { it.isNotBlank() }?.let { "$text\n$it" } ?: text
