package su.afk.yummy.tv.feature.settings.ui.tv.view

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.getString
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.utils.system.restartApplication
import su.afk.yummy.tv.core.utils.system.restartApplicationCold
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_done
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_failed
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_done
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_empty
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_failed
import su.afk.yummy.tv.feature.settings.resources.settings_interface_restart_failed
import su.afk.yummy.tv.feature.settings.resources.settings_log_recording_restart_failed
import su.afk.yummy.tv.feature.settings.resources.settings_logs_failed
import su.afk.yummy.tv.feature.settings.resources.settings_logs_saved

@Composable
internal fun SettingsTvEffectHandler(
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val context = LocalContext.current
    effect.collectAsEffect { settingsEffect ->
        when (settingsEffect) {
            SettingsState.Effect.RestartApplication -> if (!context.restartApplication()) {
                Toast.makeText(
                    context,
                    getString(Res.string.settings_interface_restart_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }

            SettingsState.Effect.ColdRestartApplication -> if (!context.restartApplicationCold()) {
                Toast.makeText(
                    context,
                    getString(Res.string.settings_log_recording_restart_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }

            // На приставках часто нет приложений для ACTION_SEND: тогда сохраняем файл в память.
            is SettingsState.Effect.ShareLogs -> {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, settingsEffect.uri.toUri())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val canShare = context.packageManager.queryIntentActivities(send, 0).isNotEmpty()
                val shared = canShare && runCatching {
                    context.startActivity(
                        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.isSuccess
                if (!shared) onEvent(SettingsState.Event.SaveLogsClicked)
            }

            is SettingsState.Effect.LogsSaved -> Toast.makeText(
                context,
                getString(Res.string.settings_logs_saved, settingsEffect.path),
                Toast.LENGTH_LONG,
            ).show()

            SettingsState.Effect.LogsFailed ->
                Toast.makeText(context, getString(Res.string.settings_logs_failed), Toast.LENGTH_LONG).show()

            SettingsState.Effect.CacheCleared ->
                Toast.makeText(context, getString(Res.string.settings_clear_cache_done), Toast.LENGTH_SHORT).show()

            SettingsState.Effect.CacheClearFailed ->
                Toast.makeText(context, getString(Res.string.settings_clear_cache_failed), Toast.LENGTH_LONG).show()

            SettingsState.Effect.GuestDataCleared ->
                Toast.makeText(context, getString(Res.string.settings_clear_guest_data_done), Toast.LENGTH_SHORT).show()

            SettingsState.Effect.GuestDataAlreadyEmpty ->
                Toast.makeText(
                    context,
                    getString(Res.string.settings_clear_guest_data_empty),
                    Toast.LENGTH_SHORT,
                ).show()

            SettingsState.Effect.GuestDataClearFailed ->
                Toast.makeText(
                    context,
                    getString(Res.string.settings_clear_guest_data_failed),
                    Toast.LENGTH_LONG,
                ).show()

            else -> Unit
        }
    }
}
