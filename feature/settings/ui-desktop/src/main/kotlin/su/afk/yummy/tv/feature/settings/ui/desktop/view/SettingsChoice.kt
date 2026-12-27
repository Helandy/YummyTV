package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill

@Composable
internal fun Choice(
    items: List<String>,
    selected: String,
    labelOf: (String) -> StringResource,
    choose: (String) -> Unit,
    tagPrefix: String = "settings",
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { option ->
            DesktopFilterPill(
                text = stringResource(labelOf(option)),
                selected = selected == option,
                onClick = { choose(option) },
                modifier = Modifier.testTag("${tagPrefix}_$option"),
            )
        }
    }
}
