package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

/**
 * Корневой каркас Desktop-приложения: применяет общую тему YummyTV, адаптивную боковую
 * навигацию и изолированную область контента с аккуратным разделителем.
 */
@Composable
fun DesktopScaffold(
    appTheme: AppTheme = AppTheme.WARM_AMBER,
    backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
    fullscreen: Boolean = false,
    modifier: Modifier = Modifier,
    navigation: @Composable (wide: Boolean) -> Unit,
    content: @Composable BoxScope.(wide: Boolean) -> Unit,
) {
    YummyDesktopTheme(appTheme = appTheme, backgroundStyle = backgroundStyle) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth > 900.dp
                if (fullscreen) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content(wide)
                    }
                } else {
                    Row(Modifier.fillMaxSize()) {
                        navigation(wide)
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = if (wide) 24.dp else 16.dp, vertical = 16.dp),
                        ) {
                            content(wide)
                        }
                    }
                }
            }
        }
    }
}
