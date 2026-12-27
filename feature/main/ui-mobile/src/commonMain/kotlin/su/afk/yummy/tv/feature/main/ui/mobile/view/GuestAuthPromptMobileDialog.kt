package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_later
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_message
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_sign_in
import su.afk.yummy.tv.feature.main.resources.main_guest_auth_prompt_title

/**
 * Диалог спустя 2 дня использования на дефолтном токене без входа:
 * предлагает авторизоваться, чтобы приложение создало персональный токен без общих лимитов.
 */
@Composable
internal fun GuestAuthPromptMobileDialog(
    visible: Boolean,
    ready: Boolean,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible || !ready) return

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
                    text = stringResource(Res.string.main_guest_auth_prompt_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.main_guest_auth_prompt_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Text(stringResource(Res.string.main_guest_auth_prompt_sign_in))
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.main_guest_auth_prompt_later))
                }
            }
        }
    }
}
