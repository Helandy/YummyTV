package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_brand
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collapse
import su.afk.yummy.tv.core.designsystem.desktop.desktop_expand
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.feature.main.ui.desktop.model.Section
import su.afk.yummy.tv.feature.main.ui.desktop.utils.toThemeStringRes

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
        targetValue = if (expanded) 232.dp else 74.dp,
        animationSpec = tween(durationMillis = 180),
    )

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(sidebarWidth),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (expanded) 6.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            ) {
                if (expanded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary,
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when (
                                    if (seasonal) {
                                        themeOverride ?: seasonalThemeAt(System.currentTimeMillis())
                                    } else {
                                        SeasonalTheme.NONE
                                    }
                                ) {
                                    SeasonalTheme.HALLOWEEN -> "🎃"
                                    SeasonalTheme.NEW_YEAR -> "❄"
                                    SeasonalTheme.NONE -> "Y"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.desktop_brand),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                val toggleDescription = stringResource(if (expanded) Res.string.desktop_collapse else Res.string.desktop_expand)
                IconButton(
                    onClick = toggle,
                    modifier = Modifier
                        .testTag("toggleSidebar")
                        .semantics { contentDescription = toggleDescription },
                ) {
                    Icon(
                        imageVector = DesktopIcons.Menu,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Section.entries.filter { !it.footer }.forEach { item ->
                SidebarNavItem(
                    title = stringResource(item.titleRes),
                    icon = item.icon,
                    selected = section == item,
                    expanded = expanded,
                    tag = item.tag,
                    onClick = { select(item) },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            Section.entries.filter { it.footer }.forEach { item ->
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
        }
    }
}
