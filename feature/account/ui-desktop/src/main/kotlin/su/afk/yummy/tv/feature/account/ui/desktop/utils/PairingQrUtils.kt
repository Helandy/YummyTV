package su.afk.yummy.tv.feature.account.ui.desktop.utils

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
        } finally {
            reader.dispose()
        }
    }
}.getOrNull()

internal fun scanPairingCamera(): String? {
    val device = System.getenv("YUMMY_CAMERA")
    val input = when {
        System.getProperty("os.name").startsWith("Mac") -> listOf("-f", "avfoundation", "-i", device ?: "0:none")
        System.getProperty("os.name").startsWith("Windows") -> listOf(
            "-f",
            "dshow",
            "-i",
            "video=" + (device ?: "Integrated Camera"),
        )
        else -> listOf("-f", "v4l2", "-i", device ?: "/dev/video0")
    }
    val dir = java.nio.file.Files.createTempDirectory("pairing").toFile()
    return try {
        val bin =
            listOf("/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg").firstOrNull { File(it).canExecute() }
                ?: "ffmpeg"
        val process = ProcessBuilder(
            listOf(bin, "-nostdin") + input +
                listOf("-t", "5", "-vf", "fps=2,scale=800:-2", "frame%d.png"),
        )
            .directory(dir).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        try {
            if (process.waitFor(
                    10,
                    java.util.concurrent.TimeUnit.SECONDS,
                )
            ) {
                dir.listFiles()?.firstNotNullOfOrNull(::readPairingQr)
            } else {
                null
            }
        } finally {
            process.destroyForcibly()
        }
    } finally {
        dir.deleteRecursively()
    }
}
