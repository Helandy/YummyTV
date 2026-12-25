package su.afk.yummy.tv.feature.account.ui.common.android.chooser

import androidx.compose.runtime.Composable

/** Диалог подтверждения удаления сохранённого аккаунта с устройства (общий для ТВ и Mobile). */
@Composable
expect fun AccountRemoveConfirmDialog(
    nickname: String,
    isTelevision: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
)
