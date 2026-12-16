package su.afk.yummy.desktop.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.desktop.resources.Res
import su.afk.yummy.desktop.resources.desktop_empty
import su.afk.yummy.desktop.resources.desktop_retry

/**
 * Единый базовый каркас для всех экранов Desktop (аналог `BaseScreen` на Android):
 * закреплённая верхняя панель `topBar`, единая обработка загрузки/ошибки/пустого состояния
 * и основная рабочая область `content`.
 */
@Composable
fun BaseDesktopScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isEmpty: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    retryTag: String = "retry",
    topBar: @Composable ColumnScope.() -> Unit = {},
    loadingContent: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    },
    emptyContent: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(Res.string.desktop_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    },
    content: @Composable BoxScope.() -> Unit,
) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        topBar()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                error != null -> {
                    Surface(
                        modifier = Modifier.align(Alignment.Center).widthIn(max = 420.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Button(onRetry, Modifier.testTag(retryTag)) {
                                Text(stringResource(Res.string.desktop_retry))
                            }
                        }
                    }
                }

                isLoading -> loadingContent()
                isEmpty -> emptyContent()
                else -> content()
            }
        }
    }
}
