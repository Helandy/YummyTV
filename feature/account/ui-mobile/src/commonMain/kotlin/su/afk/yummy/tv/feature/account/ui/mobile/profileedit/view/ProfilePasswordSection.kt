package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_change_password
import su.afk.yummy.tv.feature.account.resources.profile_confirm_password
import su.afk.yummy.tv.feature.account.resources.profile_edit_password
import su.afk.yummy.tv.feature.account.resources.profile_new_password
import su.afk.yummy.tv.feature.account.resources.profile_old_password
import su.afk.yummy.tv.feature.account.resources.profile_password_validation_error
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileSurfacePanel

@Composable
internal fun ProfilePasswordSection(
    oldPassword: String,
    newPassword: String,
    confirmPassword: String,
    isSaving: Boolean,
    validationError: Boolean,
    onOldPasswordChanged: (String) -> Unit,
    onNewPasswordChanged: (String) -> Unit,
    onConfirmPasswordChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    AccountMobileSurfacePanel {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.profile_edit_password),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                shape = MaterialTheme.shapes.large,
                value = oldPassword,
                onValueChange = onOldPasswordChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.profile_old_password)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                enabled = !isSaving,
            )
            OutlinedTextField(
                shape = MaterialTheme.shapes.large,
                value = newPassword,
                onValueChange = onNewPasswordChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.profile_new_password)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                enabled = !isSaving,
            )
            OutlinedTextField(
                shape = MaterialTheme.shapes.large,
                value = confirmPassword,
                onValueChange = onConfirmPasswordChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.profile_confirm_password)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                enabled = !isSaving,
                isError = validationError,
                supportingText = if (validationError) {
                    { Text(stringResource(Res.string.profile_password_validation_error)) }
                } else {
                    null
                },
            )
            Button(onClick = onSave, enabled = !isSaving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.profile_change_password))
            }
        }
    }
}
