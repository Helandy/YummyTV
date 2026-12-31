package su.afk.yummy.tv.feature.details.ui.tv.similar.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.TvRetryButton
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_ignore_recommendation
import su.afk.yummy.tv.feature.details.resources.details_restore_recommendation
@Composable
internal fun TvSimilarRecommendationVisibilityButton(
    ignored: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TvRetryButton(
        text = stringResource(
            if (ignored) {
                Res.string.details_restore_recommendation
            } else {
                Res.string.details_ignore_recommendation
            },
        ),
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
    )
}
