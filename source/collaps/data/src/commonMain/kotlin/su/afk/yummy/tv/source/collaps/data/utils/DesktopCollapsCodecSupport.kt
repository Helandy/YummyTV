package su.afk.yummy.tv.source.collaps.data.utils

/** VLC поддерживает программное декодирование независимо от аппаратного ускорения. */
internal class DesktopCollapsCodecSupport : CollapsCodecSupport {
    override fun supportsVp9() = true
    override fun supportsAv1() = true
}
