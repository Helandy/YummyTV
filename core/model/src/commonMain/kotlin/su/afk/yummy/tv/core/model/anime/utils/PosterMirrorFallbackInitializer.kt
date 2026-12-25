package su.afk.yummy.tv.core.model.anime.utils

/**
 * Точка расширения для опциональных модулей (например, `:external:s3mirror`),
 * регистрирующих дополнительные фолбэк-источники постеров при старте приложения.
 */
fun interface PosterMirrorFallbackInitializer {
    fun register()
}
