package su.afk.yummy.tv.source.collaps.data.utils

/**
 * Нативный `AVPlayer` на iOS не поддерживает MPEG-DASH (`.mpd`), поэтому отключаем DASH-ветку VP9/AV1,
 * чтобы Collaps всегда выбирал HLS-манифест.
 */
internal class IosCollapsCodecSupport : CollapsCodecSupport {
    override fun supportsVp9() = false
    override fun supportsAv1() = false
}
