package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Цвет для иконок, текста и столбцов прямо на фоне темы. Семантические цвета подобраны под тёмный
 * фон, и на светлом пастельные оттенки (зелёный, янтарный) сливаются с ним. Там цвет становится
 * темнее, но насыщеннее: простое смешивание с чёрным даёт тусклый грязный тон.
 * Почти серые цвета (статус «брошено») насыщенность не получают, чтобы не окрашиваться.
 */
@Composable
fun Color.onThemeBackground(): Color =
    if (MaterialTheme.colorScheme.background.luminance() > LIGHT_BACKGROUND_LUMINANCE) {
        deepenForLightBackground()
    } else {
        this
    }

private fun Color.deepenForLightBackground(): Color {
    val maxChannel = maxOf(red, green, blue)
    val minChannel = minOf(red, green, blue)
    val delta = maxChannel - minChannel
    val hue = when {
        delta == 0f -> 0f
        maxChannel == red -> (60f * (((green - blue) / delta) % 6f) + 360f) % 360f
        maxChannel == green -> 60f * (((blue - red) / delta) + 2f)
        else -> 60f * (((red - green) / delta) + 4f)
    }
    var saturation = if (maxChannel == 0f) 0f else delta / maxChannel
    if (saturation > GRAY_SATURATION_LIMIT) {
        saturation = saturation.coerceAtLeast(MIN_SATURATION)
    }
    val value = maxChannel.coerceAtMost(MAX_VALUE)
    return Color.hsv(hue = hue, saturation = saturation, value = value, alpha = alpha)
}

private const val LIGHT_BACKGROUND_LUMINANCE = 0.5f
private const val GRAY_SATURATION_LIMIT = 0.2f
private const val MIN_SATURATION = 0.85f
private const val MAX_VALUE = 0.68f
