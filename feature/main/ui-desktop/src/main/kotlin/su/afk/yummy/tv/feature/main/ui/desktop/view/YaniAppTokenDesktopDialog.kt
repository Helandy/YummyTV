package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_message
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_ok
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_title

/**
 * Desktop-диалог о достижении лимита developer-приложений на аккаунте Yani со ссылкой на `https://yummyid.me`.
 */
@Composable
internal fun YaniAppTokenDesktopDialog(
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
            modifier = Modifier.widthIn(min = 380.dp, max = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(Res.string.main_app_token_limit_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = buildAnnotatedString {
                        append(message)
                        val start = message.indexOf(YUMMY_ID_URL)
                        if (start >= 0) {
                            addLink(
                                url = LinkAnnotation.Url(
                                    url = YUMMY_ID_URL,
                                    styles = TextLinkStyles(style = linkStyle),
                                ),
                                start = start,
                                end = start + YUMMY_ID_URL.length,
                            )
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopPrimaryPill(
                        text = stringResource(Res.string.main_app_token_limit_ok),
                        onClick = onDismiss,
                        height = 40.dp,
                    )
                }
            }
        }
    }
}

private const val YUMMY_ID_URL = "https://yummyid.me"
