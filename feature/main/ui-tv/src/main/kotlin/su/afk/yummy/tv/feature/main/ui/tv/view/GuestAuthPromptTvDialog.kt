package su.afk.yummy.tv.feature.main.ui.tv.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_later
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_message
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_sign_in
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_title

/**
 * TV-диалог спустя 2 дня использования на дефолтном токене без входа:
 * предлагает авторизоваться для получения персонального токена без общих лимитов.
 */
@Composable
internal fun GuestAuthPromptTvDialog(
    visible: Boolean,
    ready: Boolean,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible || !ready) return

    val signInFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requestFocusUntilTimeout(signInFocusRequester) }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.main_guest_auth_prompt_title)) },
        text = { Text(stringResource(Res.string.main_guest_auth_prompt_message)) },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(stringResource(Res.string.main_guest_auth_prompt_later))
            }
            TvDialogButton(
                onClick = onSignIn,
                modifier = Modifier.focusRequester(signInFocusRequester),
            ) {
                Text(stringResource(Res.string.main_guest_auth_prompt_sign_in))
            }
        },
    )
}
