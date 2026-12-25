package su.afk.yummy.tv.feature.player.ui.mobile.view

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_adaptive_quality_current_limit
import su.afk.yummy.tv.feature.player.resources.player_adaptive_quality_hint
import su.afk.yummy.tv.feature.player.resources.player_adaptive_quality_title
import su.afk.yummy.tv.feature.player.resources.player_quality_best
import su.afk.yummy.tv.feature.player.resources.player_quality_title
import su.afk.yummy.tv.feature.player.resources.player_server_title

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuActions
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuModel
import su.afk.yummy.tv.feature.player.ui.mobile.utils.buildQualityStatusText
import su.afk.yummy.tv.feature.player.ui.mobile.utils.qualityAccentColor

/**
 * Страница «Качество»: переключатель адаптивного режима и список качеств. При адаптации список
 * выбирает потолок качества (плюс «Лучшее» — без потолка), иначе — конкретное качество.
 */
@Composable
internal fun MobilePlayerQualityPage(
    model: MobilePlayerSettingsMenuModel,
    actions: MobilePlayerSettingsMenuActions,
    onBack: () -> Unit,
) {
    val bestLabel = stringResource(Res.string.player_quality_best)
    Column(modifier = Modifier.fillMaxWidth()) {
        MobilePlayerMenuPageHeader(title = stringResource(Res.string.player_quality_title), onBack = onBack)
        if (model.servers.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.player_server_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            model.servers.forEach { server ->
                MobilePlayerMenuRow(
                    label = server,
                    modifier = Modifier.testTag("player_server_$server"),
                    trailing = MobilePlayerMenuRowTrailing.Choice(server == model.selectedServer),
                    onClick = { actions.onServerSelected(server) },
                )
            }
            Text(
                text = stringResource(Res.string.player_quality_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        if (model.qualities.size > 1) {
            MobilePlayerMenuRow(
                label = stringResource(Res.string.player_adaptive_quality_title),
                trailing = MobilePlayerMenuRowTrailing.Toggle(model.adaptiveQuality),
                onClick = { actions.onAdaptiveQualityChange(!model.adaptiveQuality) },
            )
            val statusText = if (model.adaptiveQuality) {
                val current = model.selectedQuality.orEmpty()
                val limit = if (model.adaptiveLimitBest) bestLabel else model.adaptiveLimitQuality.orEmpty()
                buildQualityStatusText(
                    text = stringResource(Res.string.player_adaptive_quality_current_limit, current, limit),
                    current = current,
                    currentColor = qualityAccentColor(current),
                    limit = limit,
                    limitColor = if (model.adaptiveLimitBest) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        qualityAccentColor(limit)
                    },
                )
            } else {
                AnnotatedString(stringResource(Res.string.player_adaptive_quality_hint))
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 52.dp, end = 8.dp, bottom = 8.dp),
            )
        }
        if (model.adaptiveQuality) {
            MobilePlayerMenuRow(
                label = bestLabel,
                labelColor = MaterialTheme.colorScheme.primary,
                trailing = MobilePlayerMenuRowTrailing.Choice(model.adaptiveLimitBest),
                onClick = {
                    actions.onAdaptiveLimitBestSelected()
                    onBack()
                },
            )
        }
        // От лучшего к худшему, как у YouTube: список качеств приходит по возрастанию.
        model.qualities.asReversed().forEach { quality ->
            val selected = if (model.adaptiveQuality) {
                !model.adaptiveLimitBest && quality == model.adaptiveLimitQuality
            } else {
                quality == model.selectedQuality
            }
            MobilePlayerMenuRow(
                label = quality,
                labelColor = qualityAccentColor(quality) ?: MaterialTheme.colorScheme.onSurface,
                trailing = MobilePlayerMenuRowTrailing.Choice(selected),
                onClick = {
                    if (model.adaptiveQuality) {
                        actions.onAdaptiveLimitSelected(quality)
                    } else {
                        actions.onQualitySelected(quality)
                    }
                    onBack()
                },
            )
        }
    }
}
