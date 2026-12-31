package su.afk.yummy.tv.feature.catalog.ui.tv.view.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filters
import su.afk.yummy.tv.feature.catalog.resources.search_filters_apply
import su.afk.yummy.tv.feature.catalog.resources.search_filters_reset
import su.afk.yummy.tv.feature.catalog.ui.tv.view.SelectableRow
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
internal fun CatalogFilterHeaderRow(
    initialFocusRequester: FocusRequester,
    resetFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.search_filters),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectableRow(
                label = stringResource(Res.string.search_filters_apply),
                selected = true,
                onClick = onApply,
                modifier = Modifier
                    .focusRequester(initialFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = resetFocusRequester
                        down = downFocusRequester
                    },
            )
            SelectableRow(
                label = stringResource(Res.string.search_filters_reset),
                selected = false,
                onClick = onReset,
                modifier = Modifier
                    .focusRequester(resetFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        left = initialFocusRequester
                        right = closeFocusRequester
                        down = downFocusRequester
                    },
            )
            SelectableRow(
                label = androidStringResource(CoreR.string.common_close),
                selected = false,
                onClick = onClose,
                modifier = Modifier
                    .focusRequester(closeFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        left = resetFocusRequester
                        right = FocusRequester.Cancel
                        down = downFocusRequester
                    },
            )
        }
    }
}
