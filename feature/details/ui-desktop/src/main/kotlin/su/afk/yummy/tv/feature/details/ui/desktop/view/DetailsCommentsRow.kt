package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_comments
import su.afk.yummy.tv.feature.details.resources.details_new_search

/**
 * Последняя строка ленты деталей в стиле TV (`DetailsCommentsRow`):
 * широкая ссылка на «Комментарии» слева и кнопка «Новый поиск» справа.
 */
@Composable
internal fun DetailsCommentsRow(
    commentsBadge: String?,
    onCommentsClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchInteraction = remember { MutableInteractionSource() }
    val searchHovered by searchInteraction.collectIsHoveredAsState()
    val searchBorder by animateColorAsState(
        targetValue = if (searchHovered) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(140),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailsLinkRow(
            label = stringResource(Res.string.details_comments),
            icon = DesktopIcons.Chat,
            badge = commentsBadge,
            onClick = onCommentsClick,
            modifier = Modifier.weight(1f).testTag("title_comments"),
        )
        Surface(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .hoverable(searchInteraction)
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("detailsSearch")
                .clickable(interactionSource = searchInteraction, indication = null, onClick = onSearchClick),
            shape = MaterialTheme.shapes.medium,
            color = if (searchHovered) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(if (searchHovered) 2.dp else 0.dp, searchBorder),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = DesktopIcons.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(Res.string.details_new_search),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
