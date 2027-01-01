package su.afk.yummy.tv.feature.details.ui.tv.full.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.QrCode
import su.afk.yummy.tv.core.designsystem.focus.TvFocusableButton
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_external_rating_close
import su.afk.yummy.tv.feature.details.resources.details_external_rating_open_browser
import su.afk.yummy.tv.feature.details.resources.details_external_rating_scan

/** Диалог перехода на внешнюю площадку рейтинга с ТВ: показывает QR-код и кнопку открытия в браузере. */
@Composable
internal fun ExternalRatingLinkDialog(
    title: String,
    url: String,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .tvBackKeyForwarding()
                .widthIn(max = 720.dp),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QrCode(content = url, size = 220.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.details_external_rating_scan),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvFocusableButton(
                        text = stringResource(Res.string.details_external_rating_open_browser),
                        onClick = {
                            onOpenInBrowser()
                            onDismiss()
                        },
                    )
                    TvFocusableButton(
                        text = stringResource(Res.string.details_external_rating_close),
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}
