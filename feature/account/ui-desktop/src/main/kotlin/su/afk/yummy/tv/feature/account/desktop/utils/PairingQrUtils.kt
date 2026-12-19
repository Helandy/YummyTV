package su.afk.yummy.tv.feature.account.desktop.utils

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.io.File
import javax.imageio.ImageIO

/** Decode a bounded image locally. The shared pairing flow validates the decoded payload. */
internal fun readPairingQr(file: File): String? = runCatching {
    require(file.length() in 1..16_000_000L)
    ImageIO.createImageInputStream(file).use { stream ->
        val reader = ImageIO.getImageReaders(stream).next()
        try {
            reader.input = stream
            val width = reader.getWidth(0)
            val height = reader.getHeight(0)
            require(width.toLong() * height in 1..16_000_000L)
            val pixels = reader.read(0).getRGB(0, 0, width, height, null, 0, width)
            QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels)))).text
        } finally { reader.dispose() }
    }
}.getOrNull()
