package su.afk.yummy.tv.feature.catalog.ui.tv.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filters
/** Высота совпадает с полем поиска (минимум OutlinedTextField), чтобы ряд шапки был ровным. */
internal val CatalogTvHeaderButtonHeight = 56.dp

/** Кнопка фильтров: иконка в том же виде, что у кнопки случайного аниме; число выбранных фильтров — бейджем. */
@Composable
internal fun FilterButton(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.search_filters)

    Button(
        onClick = onClick,
        modifier = modifier
            .size(CatalogTvHeaderButtonHeight)
            .semantics { contentDescription = description },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) colors.primary else Color.Transparent,
            contentColor = if (focused) colors.onPrimary else colors.onSurface,
        ),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) colors.primary else colors.outline,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        BadgedBox(
            badge = {
                if (activeCount > 0) {
                    Badge { Text(activeCount.coerceAtMost(99).toString()) }
                }
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
            )
        }
    }
}
