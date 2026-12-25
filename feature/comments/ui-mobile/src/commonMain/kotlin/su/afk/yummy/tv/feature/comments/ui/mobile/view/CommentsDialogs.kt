package su.afk.yummy.tv.feature.comments.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.domain.comments.model.Comment
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_delete_message
import su.afk.yummy.tv.feature.comments.resources.comments_delete_title
import su.afk.yummy.tv.feature.comments.resources.comments_report_message
import su.afk.yummy.tv.feature.comments.resources.comments_report_title
import su.afk.yummy.tv.feature.comments.utils.labelRes

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun CommentsDialogs(
    pendingDelete: Comment?,
    pendingReport: Comment?,
    isMutating: Boolean,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onReportConfirm: (CommentReportReason) -> Unit,
    onReportDismiss: () -> Unit,
) {
    if (pendingDelete != null) {
        MobileAlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text(stringResource(Res.string.comments_delete_title)) },
            confirmText = stringResource(DesignSystemRes.string.common_delete),
            onConfirm = onDeleteConfirm,
            confirmEnabled = !isMutating,
            dismissText = stringResource(DesignSystemRes.string.common_cancel),
            onDismiss = onDeleteDismiss,
            dismissEnabled = !isMutating,
            content = { Text(stringResource(Res.string.comments_delete_message)) },
        )
    }
    if (pendingReport != null) {
        BaseBottomSheet(
            onDismissRequest = onReportDismiss,
            titleContent = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.comments_report_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.comments_report_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            verticalArrangement = Arrangement.spacedBy(12.dp),
            scrollableContent = true,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CommentReportReason.entries.forEach { reason ->
                    ReportReasonRow(
                        reason = reason,
                        enabled = !isMutating,
                        onClick = { onReportConfirm(reason) },
                    )
                }
            }
            TextButton(
                onClick = onReportDismiss,
                enabled = !isMutating,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(DesignSystemRes.string.common_cancel))
            }
        }
    }
}

@Composable
private fun ReportReasonRow(
    reason: CommentReportReason,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.64f else 0.34f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Flag,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(7.dp),
        )
        Text(
            text = stringResource(reason.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
