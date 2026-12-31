package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.posterUrls

/**
 * Blurred, cropped poster behind the hero content, dimmed by a scrim so the
 * text stays readable. On devices without RenderEffect support (API < 31)
 * blur is a no-op — the scrim alone keeps contrast.
 */
@Composable
internal fun HeroBackdrop(details: AnimeDetails) {
    val surface = MaterialTheme.colorScheme.surface
    // Те же ссылки, что у постера хиро: картинка одна, второй раз она берётся из кэша, а не из сети.
    val backdropUrls = details.poster.posterUrls()
    if (backdropUrls.isNotEmpty()) HeroBackdropImage(backdropUrls, surface)
    HeroBottomFade()
}

@Composable
private fun HeroBackdropImage(
    backdropUrls: List<String>,
    surface: Color,
) {
    FallbackAsyncImage(
        models = backdropUrls,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = 0.7f,
        modifier = Modifier
            .fillMaxSize()
            .blur(HERO_BACKDROP_BLUR),
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        surface.copy(alpha = 0.25f),
                        surface.copy(alpha = 0.6f),
                    ),
                ),
            ),
    )
    // Виньетка: арт «светит» из-за постера справа сверху и уходит в тень к краям.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, surface.copy(alpha = 0.7f)),
                    center = Offset(size.width * 0.85f, size.height * 0.2f),
                    radius = size.maxDimension * 0.75f,
                )
                onDrawBehind { drawRect(brush) }
            },
    )
    // Слева текст — гасим фон сильнее, справа арт остаётся ярким (как в карусели на главной).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(surface.copy(alpha = 0.9f), Color.Transparent),
                ),
            ),
    )
}

/** Плавно растворяет низ хиро в фон ленты, чтобы не было резкой границы перед описанием. */
@Composable
private fun HeroBottomFade() {
    val background = MaterialTheme.colorScheme.background
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HERO_FADE_HEIGHT)
                .background(
                    Brush.verticalGradient(
                        0f to background.copy(alpha = 0f),
                        0.25f to background.copy(alpha = 0.18f),
                        0.5f to background.copy(alpha = 0.5f),
                        0.75f to background.copy(alpha = 0.82f),
                        1f to background,
                    ),
                ),
        )
    }
}

private val HERO_FADE_HEIGHT = 220.dp
