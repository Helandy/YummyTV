package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.season_off
import su.afk.yummy.tv.core.designsystem.desktop.season_offer
import su.afk.yummy.tv.core.designsystem.desktop.tour_done
import su.afk.yummy.tv.feature.main.MainState

@Composable
internal fun DesktopGuide(
    showSeasonalOffer: Boolean,
    onEvent: (MainState.Event) -> Unit,
    modifier: Modifier,
) {
    if (!showSeasonalOffer) return
    ElevatedCard(modifier.padding(12.dp)) {
        Text(stringResource(Res.string.season_offer), modifier = Modifier.padding(12.dp))
        Row {
            TextButton(
                onClick = { onEvent(MainState.Event.SeasonalPromptAnswered(disable = false)) },
                modifier = Modifier.testTag("keepSeason"),
            ) { Text(stringResource(Res.string.tour_done)) }
            TextButton(
                onClick = { onEvent(MainState.Event.SeasonalPromptAnswered(disable = true)) },
                modifier = Modifier.testTag("disableSeason"),
            ) { Text(stringResource(Res.string.season_off)) }
        }
    }
}
