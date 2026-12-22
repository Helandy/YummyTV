package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.feature.settings.presentation.R
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.icon
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

/**
 * Третья колонка: списки, по которым блок новых серий отбирает тайтлы. Выбор множественный,
 * поэтому OK переключает список и колонку не закрывает — в отличие от обычных пикеров.
 */
@Composable
internal fun NewEpisodesSourcesPanel(
    selected: Set<NewEpisodesSource>,
    upFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester?,
    onToggle: (NewEpisodesSource) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        NewEpisodesSource.entries.forEachIndexed { index, source ->
            key(source) {
                ToggleRow(
                    label = source.label(),
                    enabled = source in selected,
                    onClick = { onToggle(source) },
                    icon = source.icon(),
                    iconColor = source.color(),
                    modifier = Modifier
                        .then(
                            if (index == 0 && contentFocusRequester != null) {
                                Modifier.focusRequester(contentFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .restoreCategoryFocusOnLeft(upFocusRequester),
                )
            }
        }
    }
}
