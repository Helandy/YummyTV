package su.afk.yummy.tv.feature.details.ui.mobile.similar.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.tabs.MobileTabTransition
import su.afk.yummy.tv.core.designsystem.mobile.tabs.MobileTextTabs
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_similar_source_ai
import su.afk.yummy.tv.feature.details.resources.details_mobile_similar_source_site
@Composable
internal fun SimilarSourceTabs(
    fromAi: Boolean,
    onSourceSelected: (fromAi: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    transition: (() -> MobileTabTransition)? = null,
) {
    MobileTextTabs(
        titles = listOf(
            stringResource(Res.string.details_mobile_similar_source_site),
            stringResource(Res.string.details_mobile_similar_source_ai),
        ),
        selectedIndex = if (fromAi) 1 else 0,
        onSelected = { onSourceSelected(it == 1) },
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        transition = transition,
    )
}
