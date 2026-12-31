package su.afk.yummy.tv.core.designsystem.error

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

@Composable
internal actual fun resolveAndroidStringRes(
    resId: Int,
    args: List<Any>,
): String = stringResource(resId, *args.toTypedArray())
