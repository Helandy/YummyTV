package su.afk.yummy.tv.source.collaps.data.utils

/** libmpv и VLC поддерживают программное декодирование независимо от аппаратного ускорения. */
internal class DesktopCollapsCodecSupport : CollapsCodecSupport {
    override fun supportsVp9() = true
    override fun supportsAv1() = true
}
