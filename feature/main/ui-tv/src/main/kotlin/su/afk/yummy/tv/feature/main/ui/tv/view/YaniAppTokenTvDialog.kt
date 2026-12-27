package su.afk.yummy.tv.feature.main.ui.tv.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.utils.addUrlHighlights
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_message
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_ok
import su.afk.yummy.tv.feature.main.resources.main_app_token_limit_title

/**
 * TV-диалог о достижении лимита developer-приложений на аккаунте Yani со ссылкой на `https://yummyid.me`.
 */
@Composable
internal fun YaniAppTokenTvDialog(
    visible: Boolean,
    ready: Boolean,
    onDismiss: () -> Unit,
) {
    if (!visible || !ready) return

    val okFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requestFocusUntilTimeout(okFocusRequester) }

    val message = stringResource(Res.string.main_app_token_limit_message)
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.main_app_token_limit_title)) },
        text = {
            Text(
                text = buildAnnotatedString {
                    append(message)
                    addUrlHighlights(message, linkStyle)
                },
            )
        },
        buttons = {
            TvDialogButton(
                onClick = onDismiss,
                modifier = Modifier.focusRequester(okFocusRequester),
            ) {
                Text(stringResource(Res.string.main_app_token_limit_ok))
            }
        },
    )
}
