package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.ui.common.android.utils.SUBTITLE_SYNC_MAX_OFFSET_MS
import su.afk.yummy.tv.feature.player.ui.common.android.utils.SUBTITLE_SYNC_MIN_OFFSET_MS
import su.afk.yummy.tv.feature.player.ui.common.android.utils.SUBTITLE_SYNC_OFFSET_STEP_MS
import su.afk.yummy.tv.feature.player.ui.common.android.utils.formatSubtitleSyncOffsetSeconds
import su.afk.yummy.tv.feature.player.presentation.R

/** Живая настройка сдвига тайминга субтитров с шагом ±0.5 с в боковой шторке мобильного плеера. */
@Composable
internal fun MobilePlayerSubtitleSyncSection(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
) {
    val secondsSuffix = stringResource(R.string.player_subtitle_sync_seconds_short)
    MobilePlayerSettingsSection(
        title = stringResource(R.string.player_subtitle_sync_title),
        icon = Icons.Filled.AvTimer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = { onOffsetChange(offsetMs - SUBTITLE_SYNC_OFFSET_STEP_MS) },
                enabled = offsetMs > SUBTITLE_SYNC_MIN_OFFSET_MS,
            ) {
                Text(text = stringResource(R.string.player_subtitle_sync_minus_step))
            }
            Text(
                text = formatSubtitleSyncOffsetSeconds(offsetMs, secondsSuffix),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = { onOffsetChange(offsetMs + SUBTITLE_SYNC_OFFSET_STEP_MS) },
                enabled = offsetMs < SUBTITLE_SYNC_MAX_OFFSET_MS,
            ) {
                Text(text = stringResource(R.string.player_subtitle_sync_plus_step))
            }
        }
        if (offsetMs != 0L) {
            OutlinedButton(
                onClick = { onOffsetChange(0L) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.player_subtitle_sync_reset))
            }
        }
    }
}
