package su.afk.yummy.tv.feature.account.ui.mobile.account.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator

/** Модальный лоадер выхода: блокирует интерфейс и «назад», пока сессия не очищена. */
@Composable
internal fun AccountMobileLogoutProgressDialog() {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        YummyLoadingIndicator()
    }
}
