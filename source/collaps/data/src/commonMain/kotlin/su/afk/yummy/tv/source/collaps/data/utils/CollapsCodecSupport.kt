package su.afk.yummy.tv.source.collaps.data.utils

/** Проверка поддержки видеокодеков DASH Collaps (VP9 и AV1) на текущем устройстве. */
internal interface CollapsCodecSupport {
    fun supportsVp9(): Boolean
    fun supportsAv1(): Boolean
}
