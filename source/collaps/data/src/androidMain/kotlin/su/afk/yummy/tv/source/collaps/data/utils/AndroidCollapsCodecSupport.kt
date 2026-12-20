package su.afk.yummy.tv.source.collaps.data.utils

import android.media.MediaCodecList
import android.os.Build

internal class AndroidCollapsCodecSupport() : CollapsCodecSupport {

    private val codecInfos by lazy {
        runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }.getOrDefault(emptyArray())
    }

    override fun supportsVp9(): Boolean =
        codecInfos.any { info ->
            !info.isEncoder && info.supportedTypes.any { it.equals(MIME_VP9, ignoreCase = true) }
        }

    override fun supportsAv1(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return codecInfos.any { info ->
            !info.isEncoder &&
                !info.isSoftwareOnly &&
                info.supportedTypes.any { it.equals(MIME_AV1, ignoreCase = true) }
        }
    }

    private companion object {
        const val MIME_VP9 = "video/x-vnd.on2.vp9"
        const val MIME_AV1 = "video/av01"
    }
}
