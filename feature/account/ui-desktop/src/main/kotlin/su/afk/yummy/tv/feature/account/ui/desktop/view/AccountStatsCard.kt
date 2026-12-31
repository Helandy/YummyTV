package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_stats
import su.afk.yummy.tv.core.designsystem.desktop.stats_hours
import su.afk.yummy.tv.domain.account.model.UserStats

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountStatsCard(stats: UserStats) {
    if (stats.lists.isEmpty() && stats.types.isEmpty() && stats.genres.isEmpty()) return
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DesktopSectionHeader(title = stringResource(Res.string.account_stats))
            if (stats.lists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stats.lists.forEach { entry ->
                        val hours = entry.seconds / 3600L
                        val label = if (hours >
                            0
                        ) {
                            "${entry.title} · ${stringResource(Res.string.stats_hours, hours)}"
                        } else {
                            entry.title
                        }
                        StatChip(text = label, highlight = true)
                    }
                }
            }
            if (stats.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stats.genres.take(8).forEach { genre ->
                        StatChip(text = "${genre.title} (${genre.count})", highlight = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    text: String,
    highlight: Boolean,
) {
    Surface(
        shape = CircleShape,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
