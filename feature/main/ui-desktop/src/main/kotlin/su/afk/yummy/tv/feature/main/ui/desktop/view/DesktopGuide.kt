package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.help_project
import su.afk.yummy.tv.core.designsystem.desktop.season_off
import su.afk.yummy.tv.core.designsystem.desktop.season_offer
import su.afk.yummy.tv.core.designsystem.desktop.tour_done
import su.afk.yummy.tv.core.designsystem.desktop.tour_episodes
import su.afk.yummy.tv.core.designsystem.desktop.tour_home
import su.afk.yummy.tv.core.designsystem.desktop.tour_library
import su.afk.yummy.tv.core.designsystem.desktop.tour_next
import su.afk.yummy.tv.core.designsystem.desktop.tour_title
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.main.MainState

@Composable
internal fun DesktopGuide(
    seenTours: Set<String>,
    details: Boolean,
    showSeasonalOffer: Boolean,
    onEvent: (MainState.Event) -> Unit,
    modifier: Modifier,
) {
    val id = if (details) "desktop.details" else "desktop.home"
    val uri = LocalUriHandler.current
    if (id !in seenTours) key(id) {
        var next by remember { mutableStateOf(false) }
        ElevatedCard(modifier.widthIn(max = 410.dp).padding(12.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    stringResource(
                        when {
                            details && next -> Res.string.tour_episodes
                            details -> Res.string.tour_title
                            next -> Res.string.tour_library
                            else -> Res.string.tour_home
                        },
                    ),
                )
                if (!details && next) {
                    Row {
                        TextButton(
                            onClick = { uri.openUri(COMMUNITY_TELEGRAM_URL) },
                            modifier = Modifier.testTag("joinCommunity"),
                        ) { Text("Telegram") }
                        TextButton(
                            onClick = { uri.openUri(BOOSTY_URL) },
                            modifier = Modifier.testTag("supportProject"),
                        ) { Text(stringResource(Res.string.help_project)) }
                    }
                }
                Row {
                    if (!next) {
                        TextButton(onClick = { next = true }, modifier = Modifier.testTag("guideNext")) {
                            Text(stringResource(Res.string.tour_next))
                        }
                    }
                    TextButton(
                        onClick = { onEvent(MainState.Event.OnboardingTourFinished(id)) },
                        modifier = Modifier.testTag("guideClose"),
                    ) { Text(stringResource(Res.string.tour_done)) }
                }
            }
        }
    } else if (!details && showSeasonalOffer) {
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
}
