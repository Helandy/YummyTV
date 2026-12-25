package su.afk.yummy.tv.core.designsystem.utils

import androidx.compose.ui.graphics.vector.ImageVector

expect fun dubbingLogoRes(name: String): Int?

expect fun balancerLogoRes(name: String): Int?

/** Значок балансера: пазл у внешних источников (все модули каталога source), иначе play. */
expect fun balancerFallbackIcon(name: String): ImageVector
