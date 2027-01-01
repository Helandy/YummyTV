package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.input.clickablePointer
import su.afk.yummy.tv.core.designsystem.onboarding.onboardingTarget
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalBarDecoration
import su.afk.yummy.tv.core.designsystem.seasonal.seasonalNavigationBarItemColors
import su.afk.yummy.tv.feature.main.ui.mobile.model.MobileMenuItem
import su.afk.yummy.tv.feature.main.ui.mobile.utils.mobileMainTabTargetId

/** Панель без фона вокруг капсулы: корневой каркас размещает её поверх контента. */
@Composable
internal fun <T> MobileFloatingNavigationBar(
    selectedDestination: T,
    menuItems: List<MobileMenuItem<T>>,
    upFocusRequester: FocusRequester?,
    onDestinationSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(MobileBottomBarDefaults.BarHeight)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 4.dp),
        ) {
            val textStyle = MaterialTheme.typography.labelLarge
            val textMeasurer = rememberTextMeasurer()
            val density = LocalDensity.current
            // Одна ширина для любого выбранного пункта: соседние иконки едут плавно, без скачка
            // при переходе от короткого названия к длинному и обратно.
            val labels = menuItems.map { it.label }
            val labelWidths = remember(labels, textStyle, density, textMeasurer) {
                labels.map { label ->
                    with(density) {
                        textMeasurer.measure(label, style = textStyle, maxLines = 1, softWrap = false).size.width.toDp()
                    }
                }
            }
            val longestLabel = labelWidths.maxOrNull() ?: 0.dp
            val availableWidth = maxWidth
            val widths = floatingNavigationWidths(availableWidth, menuItems.size, longestLabel)
            val hasSelection = menuItems.any { it.destination == selectedDestination }
            val colors = seasonalNavigationBarItemColors()
            Row(modifier = Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                menuItems.forEachIndexed { index, item ->
                    val selected = item.destination == selectedDestination
                    val selectionProgress = animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = tween(200),
                        label = "navigation selection",
                    )
                    val centerWidth = if (hasSelection) widths.unselected else availableWidth / menuItems.size
                    val availableLabel = (widths.selected - FloatingItemContentWidth).coerceAtLeast(0.dp)
                    val labelWidth = labelWidths[index]
                    val textScale = if (labelWidth > 0.dp) {
                        (availableLabel / labelWidth).coerceIn(0.72f, 1f)
                    } else {
                        1f
                    }
                    val indicator = animateColorAsState(
                        targetValue = if (selected) colors.selectedIndicatorColor else Color.Transparent,
                        animationSpec = tween(200),
                        label = "navigation indicator",
                    )
                    Box(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val width = if (hasSelection) {
                                    centerWidth + (widths.selected - centerWidth) * selectionProgress.value
                                } else {
                                    centerWidth
                                }
                                val widthPx = width.roundToPx().coerceIn(0, constraints.maxWidth)
                                val placeable = measurable.measure(constraints.copy(minWidth = widthPx, maxWidth = widthPx))
                                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                            }
                            .height(48.dp)
                            .testTag("main_tab")
                            .onboardingTarget(mobileMainTabTargetId(item.destination))
                            .clickablePointer()
                            .focusProperties { upFocusRequester?.takeIf { selected }?.let { up = it } }
                            .clip(CircleShape)
                            .drawBehind { drawRect(indicator.value) }
                            .selectable(selected = selected, onClick = { onDestinationSelected(item.destination) }, role = Role.Tab),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(
                            LocalContentColor provides if (selected) colors.selectedIconColor else colors.unselectedIconColor,
                        ) {
                            val labelStyle = textStyle.copy(fontSize = textStyle.fontSize * textScale)
                            FloatingNavigationItemContent(
                                item = item,
                                selected = selected,
                                selectedWidth = widths.selected,
                                inactiveWidth = centerWidth,
                                textStyle = labelStyle,
                            )
                        }
                    }
                }
            }
            SeasonalBarDecoration(Modifier.align(Alignment.TopCenter))
        }
    }
}

/** Ширина выбранного пункта зависит от самой длинной подписи, а не от текущей вкладки. */
internal data class FloatingNavigationWidths(val selected: Dp, val unselected: Dp)

internal fun floatingNavigationWidths(available: Dp, count: Int, longestLabel: Dp): FloatingNavigationWidths {
    if (count <= 0) return FloatingNavigationWidths(0.dp, 0.dp)
    if (count == 1) return FloatingNavigationWidths(available, 0.dp)

    // Обычно у каждого пункта 48 dp; на узком экране допускаем 44 dp, чтобы название не обрезалось.
    val minUnselected = minOf(48.dp, (available - longestLabel - FloatingItemContentWidth) / (count - 1))
        .coerceAtLeast(minOf(44.dp, available / count))
    val selected = (longestLabel + FloatingItemContentWidth)
        .coerceAtLeast(48.dp.coerceAtMost(available / count))
        .coerceAtMost(available - minUnselected * (count - 1))
    return FloatingNavigationWidths(selected, (available - selected) / (count - 1))
}

// Иконка/аватар до 26 dp, отступы по 8 dp и 6 dp между иконкой и подписью.
private val FloatingItemContentWidth = 48.dp

@Composable
private fun <T> FloatingNavigationItemContent(
    item: MobileMenuItem<T>,
    selected: Boolean,
    selectedWidth: Dp,
    inactiveWidth: Dp,
    textStyle: TextStyle,
) {
    val iconSize = if (item.avatarUrl.isNotBlank()) 26.dp else 24.dp
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelMaxWidth = (selectedWidth - 16.dp - iconSize - 6.dp).coerceAtLeast(0.dp)
    val labelWidth = remember(item.label, textStyle, density, textMeasurer, labelMaxWidth) {
        with(density) {
            textMeasurer.measure(item.label, style = textStyle, maxLines = 1, softWrap = false)
                .size.width.toDp().coerceAtMost(labelMaxWidth)
        }
    }
    val selectedX = ((selectedWidth - iconSize - 6.dp - labelWidth) / 2).coerceAtLeast(8.dp)
    val inactiveX = ((inactiveWidth - iconSize) / 2).coerceAtLeast(8.dp)
    val iconX = animateDpAsState(
        targetValue = if (selected) selectedX else inactiveX,
        animationSpec = tween(200),
        label = "floating icon position",
    )
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.align(Alignment.CenterStart).offset { IntOffset(iconX.value.roundToPx(), 0) }) {
            MobileMainNavigationIcon(item, selected)
        }
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset(x = selectedX + iconSize + 6.dp)
                .wrapContentWidth(Alignment.Start, unbounded = true),
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = expandHorizontally(expandFrom = Alignment.Start, animationSpec = tween(200)) + fadeIn(tween(200)),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(200)) + fadeOut(tween(144)),
            ) {
                Text(
                    text = item.label,
                    modifier = Modifier.widthIn(max = labelMaxWidth).clearAndSetSemantics {},
                    style = textStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
