package su.afk.yummy.tv.core.designsystem.baseScreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.StateMessage
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.copy
import su.afk.yummy.tv.core.designsystem.ui.resources.details
import su.afk.yummy.tv.core.designsystem.ui.resources.error_body
import su.afk.yummy.tv.core.designsystem.ui.resources.error_http_code
import su.afk.yummy.tv.core.designsystem.ui.resources.error_method
import su.afk.yummy.tv.core.designsystem.ui.resources.error_request_id
import su.afk.yummy.tv.core.designsystem.ui.resources.error_title_fallback
import su.afk.yummy.tv.core.designsystem.ui.resources.error_url
import su.afk.yummy.tv.core.designsystem.ui.resources.hide_details
import su.afk.yummy.tv.core.model.ErrorItem

@Suppress("DEPRECATION")
@Composable
fun DefaultErrorContent(
    errorItem: ErrorItem,
    onRetry: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var showDetails by remember { mutableStateOf(false) }

    val copyText = remember(errorItem) { errorItem.toClipboardText() }

    val hasDetails = remember(errorItem) {
        errorItem.code != null ||
            errorItem.method != null ||
            errorItem.url != null ||
            errorItem.requestId != null ||
            (errorItem.body?.isNotBlank() == true) ||
            (errorItem.cause?.isNotBlank() == true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StateMessage(
                title = errorItem.title.ifBlank { stringResource(Res.string.error_title_fallback) },
                icon = Icons.Filled.Warning,
                description = errorItem.message,
                fillMaxSize = false,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasDetails) {
                    OutlinedButton(
                        onClick = { showDetails = !showDetails },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            if (showDetails) {
                                stringResource(Res.string.hide_details)
                            } else {
                                stringResource(Res.string.details)
                            },
                        )
                    }
                }

                DefaultErrorRetryButton(
                    text = stringResource(Res.string.common_retry),
                    onClick = onRetry,
                    modifier = Modifier.weight(1f),
                )
            }

            AnimatedVisibility(visible = showDetails && hasDetails) {
                Column(
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                ) {
                    errorItem.code?.let {
                        Text(
                            text = stringResource(Res.string.error_http_code, it.toString()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    errorItem.method?.let {
                        Text(
                            text = stringResource(Res.string.error_method, it),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    errorItem.url?.let {
                        Text(
                            text = stringResource(Res.string.error_url, it),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    errorItem.requestId?.let {
                        Text(
                            text = stringResource(Res.string.error_request_id, it),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    errorItem.cause?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    errorItem.body?.takeIf { it.isNotBlank() }?.let { body ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(Res.string.error_body, body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(copyText)) },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(stringResource(Res.string.copy))
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultErrorRetryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(8.dp)
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (focused) colorScheme.primary else Color.Transparent
    val contentColor = if (focused) colorScheme.onPrimary else colorScheme.onSurface
    val borderColor = if (focused) colorScheme.primary else colorScheme.outline.copy(alpha = 0.72f)

    Button(
        modifier = modifier,
        onClick = onClick,
        shape = shape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = borderColor,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(text = text)
    }
}

private fun ErrorItem.toClipboardText(): String {
    val lines = buildList {
        add("Title: $title")
        add("Message: $message")
        code?.let { add("HTTP: $it") }
        method?.let { add("Method: $it") }
        url?.let { add("URL: $it") }
        requestId?.let { add("RequestId: $it") }
        cause?.let { add("Cause: $it") }
        body?.takeIf { it.isNotBlank() }?.let {
            add("")
            add("Body:")
            add(it)
        }
    }
    return lines.joinToString("\n")
}
