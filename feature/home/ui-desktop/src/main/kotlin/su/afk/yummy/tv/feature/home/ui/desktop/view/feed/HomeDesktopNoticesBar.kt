package su.afk.yummy.tv.feature.home.ui.desktop.view.feed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_undo
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.ui.desktop.model.HomeNotice

@Composable
internal fun HomeDesktopNoticesBar(
    notices: List<HomeNotice>,
    pendingContinueWatchingRemovalIds: Set<Int>,
    onUndo: (HomeNotice, HomeState.Event) -> Unit,
) {
    notices.forEach { notice ->
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = when (val text = notice.message) {
                        is UiText.Plain -> text.value
                        is UiText.ComposeRes -> stringResource(text.resource, *text.args.toTypedArray())
                        else -> text.toString()
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                val undo = notice.undo
                if (undo != null && notice.canUndo(pendingContinueWatchingRemovalIds)) {
                    DesktopTonalPill(
                        text = stringResource(Res.string.desktop_home_undo),
                        onClick = { onUndo(notice, undo) },
                        height = 34.dp,
                        modifier = Modifier.testTag("homeUndo_${notice.serial}"),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeDesktopAnnouncementCard(
    title: String?,
    message: String?,
    buttonText: String?,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = DesktopIcons.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                title?.takeIf { it.isNotBlank() }?.let { titleText ->
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                message?.takeIf { it.isNotBlank() }?.let { body ->
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DesktopTonalPill(
                text = buttonText?.takeIf { it.isNotBlank() } ?: "×",
                onClick = onDismiss,
                height = 34.dp,
                modifier = Modifier.testTag("homeAnnouncement"),
            )
        }
    }
}
