package su.afk.yummy.tv.feature.account.ui.mobile.view.profile

import android.os.Build

internal actual fun isWideBannerAvifSupported(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
