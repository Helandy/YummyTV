package su.afk.yummy.tv.core.designsystem.seasonal

import coil3.gif.repeatCount
import coil3.request.ImageRequest

internal actual fun ImageRequest.Builder.platformRepeatCountZero(): ImageRequest.Builder =
    repeatCount(0)
