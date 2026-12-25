package su.afk.yummy.tv.feature.player.ui.tv.view.player

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme

/** Промпты по центру не тянутся во всю ширину ТВ: отступ от краёв и предельная ширина. */
internal val TV_PLAYER_PROMPT_SIDE_MARGIN = 64.dp
internal val TV_PLAYER_PROMPT_MAX_WIDTH = 560.dp

/**
 * Промпт конца серии: основное действие слева, вторичное справа (если есть). Фокус по умолчанию
 * получает основное через [primaryFocusRequester] (его запрашивает TvPlayerFocusEffects).
 */
@Composable
internal fun TvPlayerEndPrompt(
    visible: Boolean,
    title: String,
    primaryLabel: String,
    secondaryLabel: String?,
    primaryFocusRequester: FocusRequester,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    /** Вторая строка под заголовком, как в диалоге со списком озвучек. */
    subtitle: String? = null,
    /** Дополнительное действие отдельной строкой снизу (например, «Выйти»). */
    tertiaryLabel: String? = null,
    onTertiary: (() -> Unit)? = null,
) {
    if (!visible) return

    Box(
        modifier = modifier
            .padding(horizontal = TV_PLAYER_PROMPT_SIDE_MARGIN)
            .widthIn(max = TV_PLAYER_PROMPT_MAX_WIDTH)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(horizontal = 28.dp, vertical = 22.dp),
    ) {
        Column(
            modifier = Modifier.width(IntrinsicSize.Max),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = if (secondaryLabel != null) Modifier.fillMaxWidth() else Modifier,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    TvControlButton(
                        onClick = onPrimary,
                        onFocused = onInteraction,
                        focusRequester = primaryFocusRequester,
                        modifier = if (secondaryLabel != null) Modifier.weight(1f) else Modifier,
                        primary = true,
                    ) { color ->
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = color,
                            maxLines = 1,
                        )
                    }
                    if (secondaryLabel != null) {
                        TvControlButton(
                            onClick = onSecondary,
                            onFocused = onInteraction,
                            modifier = Modifier.weight(1f),
                        ) { color ->
                            Text(
                                text = secondaryLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (tertiaryLabel != null && onTertiary != null) {
                    TvControlButton(
                        onClick = onTertiary,
                        onFocused = onInteraction,
                    ) { color ->
                        Text(
                            text = tertiaryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = color,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Preview(
    name = "TV End Prompt",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun TvPlayerEndPromptPreview() = ScreenPreviewTheme {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        TvPlayerEndPrompt(
            visible = true,
            title = "Серии 10 пока нет ни в одном плеере",
            subtitle = "Подписаться на уведомления о новой серии?",
            primaryLabel = "Подписаться",
            secondaryLabel = "Смотреть снова",
            primaryFocusRequester = remember { FocusRequester() },
            onPrimary = {},
            onSecondary = {},
            onInteraction = {},
            tertiaryLabel = "Выйти",
            onTertiary = {},
        )
    }
}
