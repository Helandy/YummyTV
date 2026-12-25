package su.afk.yummy.tv.feature.library.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_mobile_remove_content_description
import su.afk.yummy.tv.feature.library.resources.library_mobile_remove_message
import su.afk.yummy.tv.feature.library.resources.library_mobile_remove_title
@Composable
internal fun LibraryMobileRemoveConfirmDialog(
    title: String,
    listTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.library_mobile_remove_title)) },
        confirmText = stringResource(Res.string.library_mobile_remove_content_description),
        onConfirm = onConfirm,
        dismissText = stringResource(DesignSystemRes.string.common_cancel),
        content = {
            Text(
                stringResource(
                    Res.string.library_mobile_remove_message,
                    title,
                    listTitle,
                )
            )
        },
    )
}
