package su.afk.yummy.tv.core.designsystem.dialog

import androidx.compose.runtime.Composable

@Composable
internal expect fun TvConfirmDialog(
    request: ConfirmDialogRequest,
    onAnswer: (Boolean) -> Unit,
    onDismiss: () -> Unit = { onAnswer(false) },
)

@Composable
internal expect fun TvChoiceDialog(
    request: ChoiceDialogRequest,
    onAnswer: (String?) -> Unit,
)
