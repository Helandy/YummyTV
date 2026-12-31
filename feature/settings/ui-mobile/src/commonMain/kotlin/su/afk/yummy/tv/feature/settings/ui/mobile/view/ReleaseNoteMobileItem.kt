package su.afk.yummy.tv.feature.settings.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.ReleaseNotesMarkdown
import su.afk.yummy.tv.feature.settings.model.ReleaseNoteItem
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_beta
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_current
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_no_notes
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
/** Карточка релиза в шторке «Что нового»: версия с отметками, дата и список изменений. */
@Composable
internal fun ReleaseNoteMobileItem(
    item: ReleaseNoteItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = item.version,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (item.isPrerelease) {
                ReleaseNoteMobileBadge(
                    text = stringResource(Res.string.settings_release_notes_beta),
                    // tertiary в теме — тёмный primaryContainer, бейдж на тёмном фоне не читался.
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (item.isCurrent) {
                ReleaseNoteMobileBadge(
                    text = stringResource(Res.string.settings_release_notes_current),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item.date?.let { date ->
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.notes.isBlank()) {
            Text(
                text = stringResource(Res.string.settings_release_notes_no_notes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ReleaseNotesMarkdown(markdown = item.notes)
        }
    }
}

@Composable
private fun ReleaseNoteMobileBadge(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
