package su.afk.yummy.tv.core.designsystem.error

import androidx.compose.runtime.Composable

@Composable
internal expect fun resolveAndroidStringRes(
    resId: Int,
    args: List<Any>,
): String
