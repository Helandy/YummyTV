package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils

/** Ограничивает сдвиг по одной оси, чтобы края изображения не заходили внутрь рамки обрезки. */
internal fun clampProfileImageCropTranslation(
    translation: Float,
    scaledImageSize: Float,
    frameSize: Float,
): Float {
    // На минимальном масштабе погрешность Float может дать отрицательный предел сдвига.
    // В этом случае центрируем изображение, не передавая пустой диапазон в coerceIn.
    val maxTranslation = ((scaledImageSize - frameSize) / 2f).coerceAtLeast(0f)
    return translation.coerceIn(-maxTranslation, maxTranslation)
}
