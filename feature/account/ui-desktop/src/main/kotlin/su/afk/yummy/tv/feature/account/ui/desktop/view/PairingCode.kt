package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import su.afk.yummy.tv.domain.account.utils.encodeLocalAuthPairingPayload

@Composable
internal fun PairingCode(
    name: String,
    pin: String,
) {
    val qr = remember(name, pin) {
        QRCodeWriter().encode(encodeLocalAuthPairingPayload(name, pin), BarcodeFormat.QR_CODE, 1, 1)
    }
    Canvas(Modifier.size(200.dp)) {
        drawRect(Color.White)
        val step = (size.width / qr.width).toInt().toFloat()
        val margin = (size.width - step * qr.width) / 2
        for (x in 0 until qr.width) {
            for (y in 0 until qr.height) {
                if (qr[x, y]) {
                    drawRect(Color.Black, Offset(margin + x * step, margin + y * step), Size(step, step))
                }
            }
        }
    }
}
