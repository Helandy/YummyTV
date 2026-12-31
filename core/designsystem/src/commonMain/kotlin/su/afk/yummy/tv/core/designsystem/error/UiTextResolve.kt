package su.afk.yummy.tv.core.designsystem.error

import androidx.compose.runtime.Composable
import io.ktor.client.plugins.ResponseException
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.error_msg_generic
import su.afk.yummy.tv.core.model.text.UiText

/** Разрешает [UiText] в строку по текущей локали: вызывается при отрисовке, а не во ViewModel. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Res -> resolveAndroidStringRes(resId, args)
    is UiText.ComposeRes -> stringResource(resource, *args.toTypedArray())
    is UiText.Failure -> if (isIoException(cause) || cause is ResponseException) {
        cause.uiMessage()
    } else {
        cause.message?.takeIf { it.isNotBlank() }
            ?: fallback?.asString()
            ?: stringResource(Res.string.error_msg_generic)
    }
}
