package su.afk.yummy.tv.feature.faq.ui.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.faq.FaqState

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun FaqMobileScreenDefaultPreview() = ScreenPreviewTheme {
    FaqMobileScreen(
        state = FaqState.State,
        effect = emptyFlow(),
        onEvent = {},
    )
}
