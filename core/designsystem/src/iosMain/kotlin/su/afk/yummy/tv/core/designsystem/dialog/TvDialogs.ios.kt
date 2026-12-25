package su.afk.yummy.tv.core.designsystem.dialog

import androidx.compose.runtime.Composable

@Composable
internal actual fun TvConfirmDialog(
    request: ConfirmDialogRequest,
    onAnswer: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) = Unit

@Composable
internal actual fun TvChoiceDialog(
    request: ChoiceDialogRequest,
    onAnswer: (String?) -> Unit,
) = Unit
