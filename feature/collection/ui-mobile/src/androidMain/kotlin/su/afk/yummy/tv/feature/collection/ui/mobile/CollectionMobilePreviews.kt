package su.afk.yummy.tv.feature.collection.ui.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.feature.collection.CollectionState
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogState
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_load_error
import su.afk.yummy.tv.feature.collection.ui.mobile.catalog.CollectionsCatalogMobileScreen
import su.afk.yummy.tv.feature.collection.ui.mobile.view.CollectionsSortSelector

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CollectionMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        CollectionMobileScreen(CollectionState.State(isLoading = false), emptyFlow()) {}
    }

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun CollectionMobileScreenLoadingPreview() = ScreenPreviewTheme {
    CollectionMobileScreen(CollectionState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun CollectionMobileScreenErrorPreview() = ScreenPreviewTheme {
    CollectionMobileScreen(
        CollectionState.State(
            isLoading = false,
            error = UiText.ComposeRes(Res.string.collection_load_error),
        ),
        emptyFlow(),
    ) {}
}

@Preview(name = "Catalog Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CollectionsCatalogMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        CollectionsCatalogMobileScreen(CollectionsCatalogState.State(), emptyFlow()) {}
    }

@Preview(showBackground = true)
@Composable
private fun CollectionsSortSelectorPreview() = ScreenPreviewTheme {
    CollectionsSortSelector(selectedSort = CollectionSort.BEST, onSortSelected = {})
}
