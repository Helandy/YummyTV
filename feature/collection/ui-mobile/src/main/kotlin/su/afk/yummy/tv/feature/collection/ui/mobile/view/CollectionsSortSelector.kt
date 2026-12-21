package su.afk.yummy.tv.feature.collection.ui.mobile.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import su.afk.yummy.tv.core.designsystem.mobile.tabs.MobileTabTransition
import su.afk.yummy.tv.core.designsystem.mobile.tabs.MobileTextTabs
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.feature.collection.utils.labelRes

@Composable
internal fun CollectionsSortSelector(
    selectedSort: CollectionSort,
    onSortSelected: (CollectionSort) -> Unit,
    modifier: Modifier = Modifier,
    transition: (() -> MobileTabTransition)? = null,
) {
    val sorts = CollectionSort.entries
    MobileTextTabs(
        titles = sorts.map { stringResource(it.labelRes()) },
        selectedIndex = sorts.indexOf(selectedSort).coerceAtLeast(0),
        onSelected = { onSortSelected(sorts[it]) },
        modifier = modifier.fillMaxWidth(),
        transition = transition,
    )
}

@Preview(showBackground = true)
@Composable
private fun CollectionsSortSelectorPreview() = ScreenPreviewTheme {
    CollectionsSortSelector(selectedSort = CollectionSort.BEST, onSortSelected = {})
}
