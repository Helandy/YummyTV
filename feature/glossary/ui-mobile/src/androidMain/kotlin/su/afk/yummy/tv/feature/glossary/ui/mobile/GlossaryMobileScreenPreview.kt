package su.afk.yummy.tv.feature.glossary.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.glossary.GlossaryState

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun GlossaryMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        GlossaryMobileScreen(
            state = GlossaryState.State(),
            effect = emptyFlow(),
            onEvent = {},
        )
    }
