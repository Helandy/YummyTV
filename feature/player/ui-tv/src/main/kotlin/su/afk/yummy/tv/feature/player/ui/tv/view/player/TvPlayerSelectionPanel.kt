package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.LogoBadge
import su.afk.yummy.tv.core.designsystem.components.ScrollToTopOnChange
import su.afk.yummy.tv.core.designsystem.components.TvSourceStarButton
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors

@Composable
internal fun TvPlayerSelectionPanel(
    visible: Boolean,
    title: String,
    items: List<String>,
    selectedIndex: Int,
    selectedFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    enabledItems: List<Boolean> = emptyList(),
    disabledItemMeta: String? = null,
    /** Названия пунктов вне фокуса — акцентным цветом (озвучки и балансеры). */
    accentLabel: Boolean = false,
    /** Логотип слева от названия (студии озвучки, балансеры); без него пункты рисуются как раньше. */
    logoFor: ((String) -> Int?)? = null,
    logoFallbackIcon: ImageVector = Icons.Filled.PlayCircle,
    /** Значок по названию пункта; перекрывает [logoFallbackIcon]. */
    logoFallbackFor: ((String) -> ImageVector)? = null,
    itemTag: (Int) -> String? = { null },
    itemMeta: @Composable (index: Int) -> String? = { null },
    itemMetaContent: @Composable (index: Int, contentColor: Color) -> Unit = { index, contentColor ->
        val meta = itemMeta(index)
        if (!meta.isNullOrBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    },
    onExitDown: (() -> Unit)? = null,
    /** Пункты со звездой (параллельно [items]); переключается долгим нажатием на пункт. */
    starredItems: List<Boolean> = emptyList(),
    onItemStarToggled: ((index: Int) -> Unit)? = null,
    onItemSelected: (index: Int) -> Unit,
) {
    AnimatedVisibility(
        visible = visible && items.isNotEmpty(),
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val maxPanelHeight = (LocalConfiguration.current.screenHeightDp * 0.7f).dp
        val listState = rememberLazyListState()
        // Во время fadeOut контент ещё в композиции, а items уже может быть пустым.
        val scrollIndex = selectedIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0))
        ScrollToTopOnChange(order = items.toList(), state = listState)

        LaunchedEffect(visible, items.size, scrollIndex) {
            if (visible && items.isNotEmpty()) {
                listState.scrollToItem(scrollIndex)
            }
        }

        Column(
            modifier = Modifier
                .width(336.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(YummySemanticColors.PanelScrim)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .heightIn(max = maxPanelHeight)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val lastEnabledIndex = items.indices.lastOrNull { index ->
                    enabledItems.getOrElse(index) { true }
                }
                itemsIndexed(items, key = { index, label -> "$index-$label" }) { idx, label ->
                    val selected = idx == selectedIndex
                    val enabled = enabledItems.getOrElse(idx) { true }
                    PlayerSelectionItem(
                        label = label,
                        metaContent = { contentColor ->
                            if (!enabled && !disabledItemMeta.isNullOrBlank()) {
                                Text(
                                    text = disabledItemMeta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.62f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                itemMetaContent(idx, contentColor)
                            }
                        },
                        selected = selected,
                        enabled = enabled,
                        accentLabel = accentLabel,
                        logoName = if (logoFor != null) label else null,
                        logoRes = logoFor?.invoke(label),
                        logoFallbackIcon = logoFallbackFor?.invoke(label) ?: logoFallbackIcon,
                        modifier = (if (selected) Modifier.focusRequester(selectedFocusRequester) else Modifier)
                            .then(itemTag(idx)?.let { Modifier.testTag(it) } ?: Modifier),
                        onExitDown = if (idx == lastEnabledIndex) onExitDown else null,
                        starred = starredItems.getOrElse(idx) { false },
                        onLongClick = onItemStarToggled?.let { toggle -> { toggle(idx) } },
                        onClick = { onItemSelected(idx) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlayerSelectionItem(
    label: String,
    metaContent: @Composable (contentColor: Color) -> Unit,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    labelMaxLines: Int = 1,
    accentLabel: Boolean = false,
    /**
     * Цвет самого варианта (например, цвет субтитров): им красится название, пока строка не в
     * фокусе и не выбрана, а кружок-образец слева виден всегда — на светлом и оранжевом фоне
     * цветной текст бы не читался.
     */
    swatchColor: Color? = null,
    /** Иконка варианта слева (скорость, масштаб); красится в цвет содержимого строки. */
    icon: ImageVector? = null,
    logoName: String? = null,
    logoRes: Int? = null,
    logoFallbackIcon: ImageVector = Icons.Filled.PlayCircle,
    onExitDown: (() -> Unit)?,
    starred: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = when {
            focused -> colors.primary
            selected -> Color.White.copy(alpha = 0.86f)
            !enabled -> Color.White.copy(alpha = 0.05f)
            else -> Color.White.copy(alpha = 0.10f)
        },
        animationSpec = tween(TV_PLAYER_FOCUS_ANIMATION_DURATION_MS),
        label = "playerSelectionItemBackground",
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.primary else Color.Transparent,
        animationSpec = tween(TV_PLAYER_FOCUS_ANIMATION_DURATION_MS),
        label = "playerSelectionItemBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = (
            if (focused) {
                colors.onPrimary
            } else if (selected) {
                Color.Black
            } else {
                Color.White
            }
            )
            .let { if (enabled) it else it.copy(alpha = 0.42f) },
        animationSpec = tween(TV_PLAYER_FOCUS_ANIMATION_DURATION_MS),
        label = "playerSelectionItemContent",
    )
    // Акцент только на названии: мета остаётся нейтральной, как и на мобилке.
    val labelColor by animateColorAsState(
        targetValue = (
            when {
                focused -> colors.onPrimary
                selected -> Color.Black
                accentLabel -> colors.primary
                swatchColor != null -> swatchColor
                else -> Color.White
            }
            ).let { if (enabled) it else it.copy(alpha = 0.42f) },
        animationSpec = tween(TV_PLAYER_FOCUS_ANIMATION_DURATION_MS),
        label = "playerSelectionItemLabel",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvPlayerFocusScale(focused)
                .clip(shape)
                .background(background)
                .border(2.dp, borderColor, shape)
                .padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = modifier
                    .weight(1f)
                    .focusProperties { canFocus = enabled }
                    .onPreviewKeyEvent { event ->
                        if (
                            event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionDown &&
                            onExitDown != null
                        ) {
                            onExitDown()
                            true
                        } else {
                            false
                        }
                    }
                    .combinedClickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onLongClick = onLongClick,
                        onClick = onClick,
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (swatchColor != null) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape),
                    )
                }
                if (logoName != null) {
                    LogoBadge(logoRes = logoRes, size = 32.dp, fallbackIcon = logoFallbackIcon)
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                        maxLines = labelMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    metaContent(contentColor)
                }
            }
            if (onLongClick != null) {
                TvSourceStarButton(starred = starred, onClick = onLongClick, onLightCard = focused || selected)
            }
        }
    }
}
