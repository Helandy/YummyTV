package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.color
import su.afk.yummy.tv.core.designsystem.components.icon
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_reset
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_reset_hint
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft

@Composable
internal fun LibraryTabOrderPanel(
    order: List<LibraryTabKind>,
    upFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester?,
    onMoveUp: (LibraryTabKind) -> Unit,
    onMoveDown: (LibraryTabKind) -> Unit,
    onReset: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DetailsButtonOrderResetRow(
            onReset = onReset,
            label = stringResource(Res.string.settings_library_tabs_reset),
            hint = stringResource(Res.string.settings_library_tabs_reset_hint),
            modifier = Modifier
                .then(
                    if (contentFocusRequester != null) {
                        Modifier.focusRequester(contentFocusRequester)
                    } else {
                        Modifier
                    },
                )
                .restoreCategoryFocusOnLeft(upFocusRequester),
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        )
        // Закреплённая «История» на ТВ — отдельный пункт бокового меню, во вкладках Библиотеки её нет.
        val visibleOrder = order.filterNot { it.isPinnedFirst }
        visibleOrder.forEachIndexed { index, tab ->
            key(tab) {
                DetailsButtonOrderRow(
                    label = tab.label(),
                    position = index + 1,
                    canMoveUp = index > 0,
                    canMoveDown = index < visibleOrder.lastIndex,
                    onMoveUp = { onMoveUp(tab) },
                    onMoveDown = { onMoveDown(tab) },
                    icon = tab.icon(),
                    iconColor = tab.color(),
                )
            }
            if (index < visibleOrder.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                )
            }
        }
    }
}
