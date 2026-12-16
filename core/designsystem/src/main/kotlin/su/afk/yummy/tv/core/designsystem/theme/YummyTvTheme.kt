package su.afk.yummy.tv.core.designsystem.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YummyTvTheme(
    appTheme: AppTheme = AppTheme.WARM_AMBER,
    backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
    isTelevision: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val useTvTypography = isTelevision ?: (
        LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK ==
            Configuration.UI_MODE_TYPE_TELEVISION
        )
    val darkTheme = when (backgroundStyle) {
        BackgroundStyle.SYSTEM -> isSystemInDarkTheme()
        BackgroundStyle.LIGHT -> false
        BackgroundStyle.DARK, BackgroundStyle.AMOLED -> true
    }
    val amoled = backgroundStyle == BackgroundStyle.AMOLED
    val context = LocalContext.current
    val colorScheme = when {
        appTheme == AppTheme.DYNAMIC && isDynamicColorSupported ->
            if (darkTheme) {
                dynamicDarkColorScheme(context).withAmoled(amoled)
            } else {
                dynamicLightColorScheme(context)
            }

        else -> appTheme.toColorScheme(darkTheme = darkTheme, amoled = amoled)
    }

    // Иконки статус-бара и навигационной полосы: тёмные на светлом фоне, светлые на тёмном.
    // Тема — единственное место, знающее выбранный BackgroundStyle, поэтому синхронизируем здесь.
    val view = LocalView.current
    if (!view.isInEditMode) {
        val lightBars = !darkTheme
        val applyBars = {
            view.context.findActivity()?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                if (controller.isAppearanceLightStatusBars != lightBars) {
                    controller.isAppearanceLightStatusBars = lightBars
                }
                if (controller.isAppearanceLightNavigationBars != lightBars) {
                    controller.isAppearanceLightNavigationBars = lightBars
                }
            }
            Unit
        }
        val lastApplied = remember(view) { BooleanArray(1) to BooleanArray(1) }
        SideEffect {
            val (initialized, lastValue) = lastApplied
            if (!initialized[0] || lastValue[0] != lightBars) {
                initialized[0] = true
                lastValue[0] = lightBars
                applyBars()
            }
        }
        // Возврат из плеера/фона/PiP может сбросить флаги окна — ключ lightBars при этом не менялся.
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { applyBars() }
    }

    if (useTvTypography) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = YummyTvTypography,
            shapes = YummyShapes,
            content = content,
        )
    } else {
        // Мобильная тема: более округлые формы шкалы M3 Expressive.
        MaterialTheme(
            colorScheme = colorScheme,
            typography = YummyMobileTypography,
            shapes = YummyShapes,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Системная палитра (Material You) появилась в Android 12; ниже [AppTheme.DYNAMIC]
 * откатывается на обычную палитру, поэтому выбор темы прячем на старых версиях.
 */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val isDynamicColorSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Акцентный цвет темы для превью в списке выбора: тот, что получит `primary` после выбора,
 * с учётом светлого/тёмного фона текущего экрана. Для [AppTheme.DYNAMIC] — системный акцент.
 */
@Composable
fun AppTheme.previewColor(): Color {
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val context = LocalContext.current
    return when {
        this == AppTheme.DYNAMIC && isDynamicColorSupported ->
            if (darkSurface) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary

        else -> accentColor(darkSurface)
    }
}
