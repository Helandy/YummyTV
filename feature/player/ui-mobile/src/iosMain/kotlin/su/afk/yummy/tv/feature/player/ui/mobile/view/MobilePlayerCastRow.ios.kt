package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.AVKit.AVRoutePickerView
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIColor

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun MobilePlayerCastRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "AirPlay",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        UIKitView(
            modifier = Modifier.size(36.dp),
            factory = {
                AVRoutePickerView(frame = CGRectZero.readValue()).apply {
                    tintColor = UIColor.whiteColor
                    activeTintColor = UIColor.colorWithRed(0.25, 0.65, 1.0, 1.0)
                    prioritizesVideoDevices = true
                }
            },
        )
    }
}
