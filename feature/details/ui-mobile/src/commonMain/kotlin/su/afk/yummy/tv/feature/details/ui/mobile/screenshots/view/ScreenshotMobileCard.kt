package su.afk.yummy.tv.feature.details.ui.mobile.screenshots.view

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_mobile_screenshot
import su.afk.yummy.tv.feature.details.screenshots.utils.imageModels

@Composable
internal fun ScreenshotMobileCard(
    screenshot: AnimeScreenshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        FallbackAsyncImage(
            models = screenshot.imageModels(),
            cacheKey = screenshot.cacheKey,
            contentDescription = screenshot.episode?.let {
                stringResource(Res.string.details_episode_number, it)
            } ?: stringResource(Res.string.details_mobile_screenshot),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
        )
    }
}
