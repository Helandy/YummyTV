package su.afk.yummy.tv.feature.messages.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_ban
import su.afk.yummy.tv.feature.messages.resources.messages_ban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_ban_title
import su.afk.yummy.tv.feature.messages.resources.messages_claim
import su.afk.yummy.tv.feature.messages.resources.messages_claim_description
import su.afk.yummy.tv.feature.messages.resources.messages_claim_title
import su.afk.yummy.tv.feature.messages.resources.messages_delete_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_delete_title
import su.afk.yummy.tv.feature.messages.resources.messages_unban
import su.afk.yummy.tv.feature.messages.resources.messages_unban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_unban_title
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
@Composable
internal fun ChatManagementMobileDialogs(
    showDeleteConfirmation: Boolean,
    showClaimConfirmation: Boolean,
    showBanConfirmation: Boolean,
    isBanned: Boolean,
    isMutating: Boolean,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onClaimConfirm: () -> Unit,
    onClaimDismiss: () -> Unit,
    onBanConfirm: () -> Unit,
    onBanDismiss: () -> Unit,
) {
    if (showDeleteConfirmation) {
        MobileAlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text(stringResource(Res.string.messages_delete_title)) },
            confirmText = stringResource(DesignSystemRes.string.common_delete),
            onConfirm = onDeleteConfirm,
            confirmEnabled = !isMutating,
            dismissText = stringResource(DesignSystemRes.string.common_cancel),
            onDismiss = onDeleteDismiss,
            dismissEnabled = !isMutating,
            content = { Text(stringResource(Res.string.messages_delete_confirmation)) },
        )
    }

    if (showClaimConfirmation) {
        MobileAlertDialog(
            onDismissRequest = onClaimDismiss,
            title = { Text(stringResource(Res.string.messages_claim_title)) },
            confirmText = stringResource(Res.string.messages_claim),
            onConfirm = onClaimConfirm,
            confirmEnabled = !isMutating,
            dismissText = stringResource(DesignSystemRes.string.common_cancel),
            onDismiss = onClaimDismiss,
            dismissEnabled = !isMutating,
            content = { Text(stringResource(Res.string.messages_claim_description)) },
        )
    }

    if (showBanConfirmation) {
        MobileAlertDialog(
            onDismissRequest = onBanDismiss,
            title = {
                Text(stringResource(if (isBanned) Res.string.messages_unban_title else Res.string.messages_ban_title))
            },
            confirmText = stringResource(if (isBanned) Res.string.messages_unban else Res.string.messages_ban),
            onConfirm = onBanConfirm,
            confirmEnabled = !isMutating,
            dismissText = stringResource(DesignSystemRes.string.common_cancel),
            onDismiss = onBanDismiss,
            dismissEnabled = !isMutating,
            content = {
                Text(
                    stringResource(
                        if (isBanned) {
                            Res.string.messages_unban_confirmation
                        } else {
                            Res.string.messages_ban_confirmation
                        },
                    ),
                )
            },
        )
    }
}
