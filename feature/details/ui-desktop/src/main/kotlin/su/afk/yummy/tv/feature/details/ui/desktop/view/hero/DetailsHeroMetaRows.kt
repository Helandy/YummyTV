package su.afk.yummy.tv.feature.details.ui.desktop.view.hero

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val NEXT_EPISODE_FORMAT = DateTimeFormatter.ofPattern("E, HH:mm", Locale.getDefault())

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroMetaRow(details: AnimeDetails?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        details?.ageRating?.takeIf { it.isNotBlank() }?.let { age ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = age,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        val metaParts = buildList {
            details?.year?.takeIf { it > 0 }?.let { add(it.toString()) }
            details?.type?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        if (metaParts.isNotEmpty()) {
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        details?.status?.takeIf { it.isNotBlank() }?.let { status ->
            Text(
                text = "· $status",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        details?.views?.takeIf { it > 0 }?.let { views ->
            Text(
                text = "· ${formatViewsShort(views)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroEpisodesRow(
    details: AnimeDetails?,
    episodeWord: String,
) {
    val ep = details?.episodes ?: return
    val aired = ep.aired
    val count = ep.count
    val epProgress = when {
        aired != null && count != null && count > 0 ->
            "${stringResource(Res.string.desktop_episodes)}: $aired / $count"
        aired != null && aired > 0 ->
            "${stringResource(Res.string.desktop_episodes)}: $aired"
        count != null && count > 0 ->
            "${stringResource(Res.string.desktop_episodes)}: $count"
        else -> null
    }
    val nextEpoch = ep.nextDateEpochSeconds?.takeIf { it > System.currentTimeMillis() / 1000L }
    val nextLabel = nextEpoch?.let { epoch ->
        val nextNum = (aired ?: 0) + 1
        val formatted = Instant.ofEpochSecond(epoch)
            .atZone(ZoneId.systemDefault())
            .format(NEXT_EPISODE_FORMAT)
        "$episodeWord $nextNum — $formatted"
    }
    if (epProgress == null && nextLabel == null) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        epProgress?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
            )
        }
        nextLabel?.let { next ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            ) {
                Text(
                    text = next,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun formatViewsShort(views: Int): String = when {
    views >= 1_000_000 -> String.format(Locale.US, "%.1fM", views / 1_000_000.0)
    views >= 1_000 -> String.format(Locale.US, "%.1fK", views / 1_000.0)
    else -> views.toString()
}
