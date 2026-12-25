package su.afk.yummy.tv.feature.settings.ui.mobile.utils

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import su.afk.yummy.tv.core.utils.system.restartApplication
import su.afk.yummy.tv.core.utils.system.restartApplicationCold

@Composable
internal actual fun rememberPlatformRestartApplication(): () -> Boolean {
    val context = LocalContext.current
    return remember(context) { { context.restartApplication() } }
}

@Composable
internal actual fun rememberPlatformColdRestartApplication(): () -> Boolean {
    val context = LocalContext.current
    return remember(context) { { context.restartApplicationCold() } }
}

@Composable
internal actual fun rememberPlatformShareLogs(onFallbackSave: () -> Unit): (uri: String) -> Unit {
    val context = LocalContext.current
    return remember(context, onFallbackSave) {
        { uri ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri.toUri())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(
                    Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure { onFallbackSave() }
        }
    }
}

@Composable
internal actual fun rememberIsDebugBuild(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}
