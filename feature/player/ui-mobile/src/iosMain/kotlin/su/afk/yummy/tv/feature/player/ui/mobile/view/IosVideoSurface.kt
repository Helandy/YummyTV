package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.AVFoundation.AVLayerVideoGravityResize
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerLayer
import platform.CoreGraphics.CGRectZero
import platform.QuartzCore.CATransaction
import platform.UIKit.UIColor
import platform.UIKit.UIView
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform

/**
 * Поверхность рендеринга видео на iOS: `UIKitView` с `AVPlayerLayer` и поддержкой
 * режимов масштабирования (`FIT`/`CROP`/`STRETCH`/`ZOOM`) и pinch-to-zoom трансформации.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal fun IosVideoSurface(
    avPlayer: AVPlayer,
    resizeMode: PlayerResizeMode,
    videoTransform: MobileVideoTransform,
    modifier: Modifier = Modifier,
) {
    val gravity = when (resizeMode) {
        PlayerResizeMode.FIT -> AVLayerVideoGravityResizeAspect
        PlayerResizeMode.CROP, PlayerResizeMode.ZOOM -> AVLayerVideoGravityResizeAspectFill
        PlayerResizeMode.STRETCH -> AVLayerVideoGravityResize
    }
    UIKitView(
        factory = {
            IosPlayerLayerView(avPlayer).apply {
                backgroundColor = UIColor.blackColor
                setVideoGravity(gravity)
            }
        },
        update = { view ->
            view.setVideoGravity(gravity)
        },
        modifier = modifier.graphicsLayer {
            scaleX = videoTransform.scale
            scaleY = videoTransform.scale
            translationX = videoTransform.offset.x
            translationY = videoTransform.offset.y
        },
    )
}

@OptIn(ExperimentalForeignApi::class)
private class IosPlayerLayerView(
    player: AVPlayer,
) : UIView(frame = CGRectZero.readValue()) {
    private val playerLayer = AVPlayerLayer.playerLayerWithPlayer(player)

    init {
        layer.addSublayer(playerLayer)
        userInteractionEnabled = false
    }

    fun setVideoGravity(gravity: String?) {
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        playerLayer.videoGravity = gravity
        CATransaction.commit()
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        playerLayer.frame = bounds
        CATransaction.commit()
    }
}
