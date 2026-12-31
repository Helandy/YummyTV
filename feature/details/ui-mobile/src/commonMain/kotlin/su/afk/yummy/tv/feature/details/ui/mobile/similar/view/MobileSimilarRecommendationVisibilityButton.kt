package su.afk.yummy.tv.feature.details.ui.mobile.similar.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_ignore_recommendation
import su.afk.yummy.tv.feature.details.resources.details_restore_recommendation
@Composable
internal fun MobileSimilarRecommendationVisibilityButton(
    ignored: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(
                if (ignored) {
                    Res.string.details_restore_recommendation
                } else {
                    Res.string.details_ignore_recommendation
                },
            ),
        )
    }
}
