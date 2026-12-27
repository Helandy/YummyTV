package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun rememberDesktopShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition()
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )
    val base = MaterialTheme.colorScheme.surfaceContainer
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f),
    )
}

@Composable
fun DesktopSkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(rememberDesktopShimmerBrush()),
    )
}

@Composable
fun DesktopHomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        DesktopSkeletonBox(
            modifier = Modifier.fillMaxWidth().height(340.dp),
            shape = MaterialTheme.shapes.large,
        )
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DesktopSkeletonBox(
                    modifier = Modifier.width(220.dp).height(24.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(6) {
                        Column(
                            modifier = Modifier.width(164.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DesktopSkeletonBox(
                                modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
                            )
                            DesktopSkeletonBox(
                                modifier = Modifier.fillMaxWidth(0.85f).height(14.dp),
                                shape = RoundedCornerShape(4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopPosterGridSkeleton(
    cardWidthDp: Int = 164,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                repeat(5) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesktopSkeletonBox(
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
                        )
                        DesktopSkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.8f).height(14.dp),
                            shape = RoundedCornerShape(4.dp),
                        )
                    }
                }
            }
        }
    }
}
