package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.utils.addUrlLinks
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_message
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_ok
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_title

/**
 * Диалог о достижении лимита developer-приложений на аккаунте Yani со ссылкой на `https://yummyid.me`.
 * Показывается только если автоматическое создание не удалось и переиспользовать существующее приложение не вышло.
 */
@Composable
internal fun YaniAppTokenMobileDialog(
    visible: Boolean,
    ready: Boolean,
    onDismiss: () -> Unit,
) {
    if (!visible || !ready) return

    val message = stringResource(Res.string.main_app_token_limit_message)
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.tvBackKeyForwarding(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.main_app_token_limit_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = buildAnnotatedString {
                        append(message)
                        addUrlLinks(message, linkStyle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Text(stringResource(Res.string.main_app_token_limit_ok))
                }
            }
        }
    }
}
