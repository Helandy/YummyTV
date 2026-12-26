package su.afk.yummy.tv.android.seasonal

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.utils.system.ProcessLifecycleCoordinator

/**
 * Подменяет иконку приложения в лаунчере на праздничную: в манифесте три `activity-alias`
 * (обычная, Хэллоуин, Новый год), включён ровно один. Следит за настройкой «Праздничное
 * оформление» и датой при каждом запуске процесса.
 *
 * Применяет смену только когда приложение уходит в фон: отключение алиаса, через который запущена
 * текущая задача, закрывает её, и пользователь вылетал бы на домашний экран сразу после старта.
 */

class SeasonalAppIconSwitcher(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val appClock: AppClock,
    private val scope: CoroutineScope,
    private val getComponentState: (String) -> Int = { aliasName ->
        context.packageManager.getComponentEnabledSetting(ComponentName(context, aliasName))
    },
    private val setComponentState: (String, Int) -> Unit = { aliasName, state ->
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, aliasName),
            state,
            PackageManager.DONT_KILL_APP,
        )
    },
) : ProcessLifecycleCoordinator() {

    @Volatile
    private var desiredTheme: SeasonalTheme? = null

    override fun start() {
        super.start()
        scope.launch {
            runSuspendCatching {
                settingsStore.mainSettingsSnapshot
                    .map { snapshot ->
                        if (snapshot.seasonalDecorationsEnabled) {
                            snapshot.seasonalThemeOverride ?: seasonalThemeAt(appClock.nowMillis())
                        } else {
                            SeasonalTheme.NONE
                        }
                    }
                    .distinctUntilChanged()
                    .collect { theme -> desiredTheme = theme }
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        desiredTheme?.let(::apply)
    }

    internal fun apply(theme: SeasonalTheme) {
        // Сначала включаем целевой алиас, и только потом отключаем остальные: иначе в момент
        // переключения у приложения не остаётся ни одной активной точки входа для лаунчера.
        val (toEnable, toDisable) = ALIASES.partition { (aliasTheme, _) -> aliasTheme == theme }
        (toEnable + toDisable).forEach { (aliasTheme, aliasName) ->
            val wanted = aliasTheme == theme
            // Манифестное состояние алиаса учитывается через DEFAULT, поэтому сверяем с ним.
            val current = getComponentState(aliasName)
            val isEnabled = when (current) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> aliasTheme == SeasonalTheme.NONE
                else -> false
            }
            if (isEnabled == wanted) return@forEach
            setComponentState(
                aliasName,
                if (wanted) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
            )
        }
    }

    internal companion object {
        const val PACKAGE = "su.afk.yummy.tv.android.launcher"
        const val DEFAULT_ALIAS = "$PACKAGE.DefaultLauncherAlias"
        const val HALLOWEEN_ALIAS = "$PACKAGE.HalloweenLauncherAlias"
        const val NEW_YEAR_ALIAS = "$PACKAGE.NewYearLauncherAlias"
        val ALIASES = listOf(
            SeasonalTheme.NONE to DEFAULT_ALIAS,
            SeasonalTheme.HALLOWEEN to HALLOWEEN_ALIAS,
            SeasonalTheme.NEW_YEAR to NEW_YEAR_ALIAS,
        )
    }
}
