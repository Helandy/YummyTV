package su.afk.yummy.tv.core.designsystem.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.time.Duration.Companion.seconds
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.designsystem.tv.TvOverlayAppear

/** ТВ-вид запроса подтверждения: оверлей с кнопками [TvDialogButton], фокус сразу на подтверждении. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun TvConfirmDialog(
    request: ConfirmDialogRequest,
    onAnswer: (Boolean) -> Unit,
    /** Закрытие без выбора (Back, тап по фону); по умолчанию это отказ. */
    onDismiss: () -> Unit = { onAnswer(false) },
) {
    val focusManager = LocalFocusManager.current
    val confirmFocusRequester = remember { FocusRequester() }
    val dismissFocusRequester = remember { FocusRequester() }

    // Окно диалога получает фокус не сразу: ждём дольше стандартных 500 мс, иначе фокус остаётся нигде.
    LaunchedEffect(request) {
        focusManager.clearFocus(force = true)
        requestFocusUntilTimeout(confirmFocusRequester, timeout = 3.seconds)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.tvBackKeyForwarding()
                // диалог — отдельное окно: теги как resource-id для сценариев профиля включаем в нём заново
                .semantics { testTagsAsResourceId = true }
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            TvOverlayAppear {
                Column(
                    modifier = Modifier
                        .wrapContentSize()
                        .width(440.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(YummySemanticColors.OverlayScrim)
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .focusGroup()
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            // Back закрывает Dialog через onDismissRequest; поймав его и здесь, получим двойной onDismiss.
                            if (event.key == Key.Escape) {
                                onDismiss()
                                true
                            } else {
                                false
                            }
                        }
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    Text(
                        text = request.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    TvDialogActionsFlow(modifier = Modifier.padding(top = 6.dp)) {
                        TvDialogButton(
                            onClick = { onAnswer(false) },
                            destructive = request.dismissDestructive,
                            modifier = Modifier
                                .widthIn(min = 160.dp)
                                .testTag("confirm_dialog_dismiss")
                                .focusRequester(dismissFocusRequester),
                        ) {
                            Text(text = request.dismissText)
                        }
                        TvDialogButton(
                            onClick = { onAnswer(true) },
                            destructive = request.confirmDestructive,
                            modifier = Modifier
                                .widthIn(min = 160.dp)
                                .testTag("confirm_dialog_accept")
                                .focusRequester(confirmFocusRequester),
                        ) {
                            Text(text = request.confirmText)
                        }
                    }
                }
            }
        }
    }
}

@TvScreenPreview
@Composable
private fun TvConfirmDialogPreview() = ScreenPreviewTheme {
    TvConfirmDialog(
        request = ConfirmDialogRequest(
            title = "Праздничное оформление",
            message = "Включена сезонная тема. Вы можете оставить её или отключить в любой момент.",
            confirmText = "Оставить",
            dismissText = "Отключить",
            dismissDestructive = true,
        ),
        onAnswer = {},
    )
}

@TvScreenPreview
@Composable
private fun TvConfirmDialogLongButtonsPreview() = ScreenPreviewTheme {
    TvConfirmDialog(
        request = ConfirmDialogRequest(
            title = "Подтверждение действия",
            message = "Проверка переноса длинных подписей кнопок в FlowRow.",
            confirmText = "Оставить сезонное оформление",
            dismissText = "Отключить сейчас",
        ),
        onAnswer = {},
    )
}
