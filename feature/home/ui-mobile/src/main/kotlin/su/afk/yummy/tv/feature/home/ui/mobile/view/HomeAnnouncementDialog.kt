@file:JvmName("MobileHomeAnnouncementDialogKt")

package su.afk.yummy.tv.feature.home.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_announcement_ok
@Composable
internal fun HomeAnnouncementDialog(
    title: String?,
    message: String,
    buttonText: String?,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = title?.takeIf { it.isNotBlank() }?.let { { Text(it) } },
        confirmText = buttonText?.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.home_announcement_ok),
        onConfirm = onDismiss,
        content = { Text(message) },
    )
}
