package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Full-bleed атмосферный размытый фон из постера/кадра (паритет с TV `DetailsBody` / `HeroBackdrop`):
 * мягко тонирует верхнюю часть экрана и плавно растворяется в `background`.
 */
@Composable
fun DesktopBlurredBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                alpha = 0.42f,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(radius = 52.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
            )
            // Горизонтальное затемнение под текст слева
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to bg.copy(alpha = 0.78f),
                            0.55f to bg.copy(alpha = 0.45f),
                            1.0f to bg.copy(alpha = 0.25f),
                        ),
                    ),
            )
            // Вертикальное растворение вниз в чистый фон
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to bg.copy(alpha = 0.28f),
                            0.42f to bg.copy(alpha = 0.65f),
                            0.78f to bg.copy(alpha = 0.96f),
                            1.0f to bg,
                        ),
                    ),
            )
        }
    }
}
