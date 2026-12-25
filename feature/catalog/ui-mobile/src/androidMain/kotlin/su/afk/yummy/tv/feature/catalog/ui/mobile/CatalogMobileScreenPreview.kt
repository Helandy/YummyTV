package su.afk.yummy.tv.feature.catalog.ui.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CatalogMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        CatalogMobileScreen(CatalogDestination(), CatalogState.State(), emptyFlow()) {}
    }
