package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme

/**
 * Промпт конца серии: вторичное действие слева (если есть), основное справа. Подписи в одну строку: если
 * кнопки не помещаются рядом, основная уходит на следующую строку, а не рвёт слово.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MobilePlayerEndPrompt(
    title: String,
    primaryLabel: String,
    secondaryLabel: String?,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
    /** Вторая строка под заголовком, как в диалоге со списком озвучек. */
    subtitle: String? = null,
    /** Дополнительное действие отдельной строкой снизу (например, «Выйти»). */
    tertiaryLabel: String? = null,
    onTertiary: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .widthIn(max = 440.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (secondaryLabel != null) {
                    OutlinedButton(
                        onClick = onSecondary,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(secondaryLabel, maxLines = 1)
                    }
                }
                Button(
                    onClick = onPrimary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text(primaryLabel, maxLines = 1)
                }
            }
            if (tertiaryLabel != null && onTertiary != null) {
                TextButton(
                    onClick = onTertiary,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White.copy(alpha = 0.78f),
                    ),
                ) {
                    Text(tertiaryLabel, maxLines = 1)
                }
            }
        }
    }
}

@Preview(
    name = "Mobile End Prompt",
    device = "spec:width=915dp,height=412dp,dpi=420",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun MobilePlayerEndPromptPreview() = ScreenPreviewTheme {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        MobilePlayerEndPrompt(
            title = "Серии 10 пока нет ни в одном плеере",
            subtitle = "Подписаться на уведомления о новой серии?",
            primaryLabel = "Подписаться",
            secondaryLabel = "Смотреть снова",
            onPrimary = {},
            onSecondary = {},
            tertiaryLabel = "Выйти",
            onTertiary = {},
        )
    }
}
