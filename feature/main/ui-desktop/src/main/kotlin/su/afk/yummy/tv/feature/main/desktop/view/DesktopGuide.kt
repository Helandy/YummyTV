package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.main.desktop.DesktopWindowViewModel

@Composable
internal fun DesktopGuide(window: DesktopWindowViewModel, details: Boolean, season: String?, modifier: Modifier) {
    val tours by window.tours.collectAsState(null)
    val seen = tours ?: return
    val id = if (details) "desktop.details" else "desktop.home"
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    if (id !in seen) key(id) {
        var next by remember { mutableStateOf(false) }
        ElevatedCard(modifier.widthIn(max = 410.dp).padding(12.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(stringResource(when {
                    details && next -> Res.string.tour_episodes
                    details -> Res.string.tour_title
                    next -> Res.string.tour_library
                    else -> Res.string.tour_home
                }))
                if (!details && next) Row {
                    TextButton(onClick = { uri.openUri(COMMUNITY_TELEGRAM_URL) }, modifier = Modifier.testTag("joinCommunity")) { Text("Telegram") }
                    TextButton(onClick = { uri.openUri(BOOSTY_URL) }, modifier = Modifier.testTag("supportProject")) { Text(stringResource(Res.string.help_project)) }
                }
                Row {
                    if (!next) TextButton(onClick = { next = true }, modifier = Modifier.testTag("guideNext")) { Text(stringResource(Res.string.tour_next)) }
                    TextButton(onClick = { scope.launch { window.complete(id) } }, modifier = Modifier.testTag("guideClose")) { Text(stringResource(Res.string.tour_done)) }
                }
            }
        }
    } else if (!details && !season.isNullOrBlank()) {
        ElevatedCard(modifier.padding(12.dp)) {
            Text(stringResource(Res.string.season_offer), modifier = Modifier.padding(12.dp))
            Row {
                TextButton(onClick = { scope.launch { window.seasonalAnswer(season, false) } }, modifier = Modifier.testTag("keepSeason")) { Text(stringResource(Res.string.tour_done)) }
                TextButton(onClick = { scope.launch { window.seasonalAnswer(season, true) } }, modifier = Modifier.testTag("disableSeason")) { Text(stringResource(Res.string.season_off)) }
            }
        }
    }
}
