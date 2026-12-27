package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_account
import su.afk.yummy.tv.core.designsystem.desktop.desktop_brand
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collapse
import su.afk.yummy.tv.core.designsystem.desktop.desktop_expand
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.feature.main.ui.desktop.model.Section
import su.afk.yummy.tv.feature.main.ui.desktop.utils.toThemeStringRes

/**
 * Узкая TV-style боковая навигация (`72dp`) с плавным раскрытием (`224dp`):
 * аватар/профиль сверху, разделы с тултипами по центру, настройки и переключатель темы снизу.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Sidebar(
    themeOverride: SeasonalTheme?,
    seasonal: Boolean,
    section: Section,
    expanded: Boolean,
    theme: String,
    select: (Section) -> Unit,
    toggle: () -> Unit,
    changeTheme: (String) -> Unit,
) {
    val sidebarWidth by animateDpAsState(
        targetValue = if (expanded) 224.dp else 72.dp,
        animationSpec = tween(durationMillis = 180),
    )

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(sidebarWidth),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (expanded) 12.dp else 0.dp, vertical = 16.dp),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Верх: аватар аккаунта (как в TV-интерфейсе) + кнопка раскрытия/сворачивания
            SidebarAccountHeader(
                themeOverride = themeOverride,
                seasonal = seasonal,
                selected = section == Section.Account,
                expanded = expanded,
                onAccountClick = { select(Section.Account) },
                onToggle = toggle,
            )

            Spacer(Modifier.height(10.dp))

            // Основные разделы
            Section.entries.filter { it.showInSidebar && !it.footer }.forEach { item ->
                SidebarNavItem(
                    title = stringResource(item.titleRes),
                    icon = item.icon,
                    selected = section == item,
                    expanded = expanded,
                    tag = item.tag,
                    onClick = { select(item) },
                )
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(12.dp))

            // Нижний блок: Настройки + быстрое переключение темы + кнопка раскрытия в свёрнутом виде
            Section.entries.filter { it.showInSidebar && it.footer }.forEach { item ->
                SidebarNavItem(
                    title = stringResource(item.titleRes),
                    icon = item.icon,
                    selected = section == item,
                    expanded = expanded,
                    tag = item.tag,
                    onClick = { select(item) },
                )
            }

            val themes = ClientOptions.themes
            val nextTheme = themes[(themes.indexOf(theme).coerceAtLeast(0) + 1) % themes.size]
            SidebarNavItem(
                title = stringResource(theme.toThemeStringRes()),
                icon = DesktopIcons.Theme,
                selected = false,
                expanded = expanded,
                tag = "theme",
                onClick = { changeTheme(nextTheme) },
            )

            if (!expanded) {
                val toggleDescription = stringResource(Res.string.desktop_expand)
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.End,
                        spacingBetweenTooltipAndAnchor = 8.dp,
                    ),
                    tooltip = {
                        PlainTooltip(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Text(toggleDescription, style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = toggle,
                        modifier = Modifier
                            .size(44.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("toggleSidebar")
                            .semantics { contentDescription = toggleDescription },
                    ) {
                        Icon(
                            imageVector = DesktopIcons.Menu,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SidebarAccountHeader(
    themeOverride: SeasonalTheme?,
    seasonal: Boolean,
    selected: Boolean,
    expanded: Boolean,
    onAccountClick: () -> Unit,
    onToggle: () -> Unit,
) {
    val accountTitle = stringResource(Res.string.desktop_account)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = tween(140),
    )

    val badgeSymbol = when (
        if (seasonal) {
            themeOverride ?: seasonalThemeAt(System.currentTimeMillis())
        } else {
            SeasonalTheme.NONE
        }
    ) {
        SeasonalTheme.HALLOWEEN -> "🎃"
        SeasonalTheme.NEW_YEAR -> "❄"
        SeasonalTheme.NONE -> null
    }

    if (expanded) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .hoverable(interactionSource)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag(Section.Account.tag)
                    .semantics { contentDescription = accountTitle }
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onAccountClick),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SidebarAvatarCircle(badgeSymbol = badgeSymbol, borderColor = borderColor)
                    Column {
                        Text(
                            text = stringResource(Res.string.desktop_brand),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = accountTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            val collapseDesc = stringResource(Res.string.desktop_collapse)
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(36.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag("toggleSidebar")
                    .semantics { contentDescription = collapseDesc },
            ) {
                Icon(
                    imageVector = DesktopIcons.ChevronLeft,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.End,
                spacingBetweenTooltipAndAnchor = 8.dp,
            ),
            tooltip = {
                PlainTooltip(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(accountTitle, style = MaterialTheme.typography.labelMedium)
                }
            },
            state = rememberTooltipState(),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .hoverable(interactionSource)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag(Section.Account.tag)
                    .semantics { contentDescription = accountTitle }
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onAccountClick),
            ) {
                SidebarAvatarCircle(badgeSymbol = badgeSymbol, borderColor = borderColor)
            }
        }
    }
}

@Composable
private fun SidebarAvatarCircle(
    badgeSymbol: String?,
    borderColor: Color,
) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ),
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (badgeSymbol != null) {
                Text(
                    text = badgeSymbol,
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Icon(
                    imageVector = DesktopIcons.Account,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
