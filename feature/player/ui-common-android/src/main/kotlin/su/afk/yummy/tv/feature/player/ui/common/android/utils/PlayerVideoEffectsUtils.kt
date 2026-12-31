package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.player.ui.common.android.service.Anime4kRestoreGlEffect
import su.afk.yummy.tv.feature.player.ui.common.android.service.DeblurDogGlEffect

internal const val VIDEO_ENHANCEMENT_AUTO_DISABLE_MAX_HEIGHT = 1080
internal const val VIDEO_ENHANCEMENT_AUTO_DISABLE_MAX_WIDTH = 1920

/**
 * Считает кадр строго выше 1080p (например, 1440p, 4K, широкоформатный 2560×1080):
 * 1080p включительно (1920×1080, 1920×800, 1440×1080) остаётся с улучшением.
 */
internal fun isAbove1080p(
    width: Int,
    height: Int,
): Boolean = height > VIDEO_ENHANCEMENT_AUTO_DISABLE_MAX_HEIGHT ||
    width > VIDEO_ENHANCEMENT_AUTO_DISABLE_MAX_WIDTH

/**
 * Эффективный режим улучшения для текущего кадра. При включённом [disableOn1080p] видео строго
 * выше 1080p получает [VideoEnhancementMode.OFF], полностью освобождая GL-конвейер. На 1080p и ниже
 * (включая старт до первого кадра 0×0) сохраняется выбранный [configuredMode].
 */
internal fun effectiveVideoEnhancementMode(
    configuredMode: VideoEnhancementMode,
    disableOn1080p: Boolean,
    videoWidth: Int,
    videoHeight: Int,
): VideoEnhancementMode {
    if (configuredMode == VideoEnhancementMode.OFF) return VideoEnhancementMode.OFF
    if (!disableOn1080p) return configuredMode
    return if (isAbove1080p(videoWidth, videoHeight)) {
        VideoEnhancementMode.OFF
    } else {
        configuredMode
    }
}

/**
 * Эффекты режима улучшения видео; для [VideoEnhancementMode.OFF] — пусто. Оба эффекта работают на исходном
 * разрешении кадра. Апскейла в цепочке нет: бикубик на 4K-кадре (16 выборок на пиксель) не тянут GPU
 * ТВ-приставок, картинка отстаёт от звука. До размера экрана кадр растягивает аппаратный скейлер вывода.
 */
@OptIn(UnstableApi::class)
internal fun VideoEnhancementMode.videoEffects(): List<Effect> = when (this) {
    VideoEnhancementMode.OFF -> emptyList()
    VideoEnhancementMode.SHARPEN -> listOf(DeblurDogGlEffect())
    VideoEnhancementMode.QUALITY -> listOf(Anime4kRestoreGlEffect())
}
