package su.afk.yummy.tv.feature.player.ui.common.android

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_subtitle_background_none
import su.afk.yummy.tv.feature.player.resources.player_subtitle_background_solid
import su.afk.yummy.tv.feature.player.resources.player_subtitle_background_translucent
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_blue
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_cyan
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_green
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_orange
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_pink
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_purple
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_red
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_white
import su.afk.yummy.tv.feature.player.resources.player_subtitle_color_yellow
import su.afk.yummy.tv.feature.player.resources.player_subtitle_edge_none
import su.afk.yummy.tv.feature.player.resources.player_subtitle_edge_outline
import su.afk.yummy.tv.feature.player.resources.player_subtitle_edge_shadow

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.Title
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleBackground
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleEdge
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleTextColor

/**
 * Границы и шаги стиля субтитров для боковой панели плеера — общие для мобилки и ТВ, совпадают с
 * клампами DataStore (размер 50..200, отступ 0..20).
 */
object PlayerSubtitleStyleOptions {
    val textSizeRange: IntRange = 50..200
    const val TEXT_SIZE_STEP: Int = 10
    val offsetRange: IntRange = 0..20
    const val OFFSET_STEP: Int = 1

    /** Все допустимые размеры — варианты для списка выбора на ТВ. */
    val textSizeValues: List<Int> = textSizeRange.step(TEXT_SIZE_STEP).toList()

    /** Все допустимые отступы — варианты для списка выбора на ТВ. */
    val offsetValues: List<Int> = offsetRange.step(OFFSET_STEP).toList()
}

@Composable
fun PlayerSubtitleTextColor.label(): String = stringResource(
    when (this) {
        PlayerSubtitleTextColor.WHITE -> Res.string.player_subtitle_color_white
        PlayerSubtitleTextColor.YELLOW -> Res.string.player_subtitle_color_yellow
        PlayerSubtitleTextColor.CYAN -> Res.string.player_subtitle_color_cyan
        PlayerSubtitleTextColor.GREEN -> Res.string.player_subtitle_color_green
        PlayerSubtitleTextColor.ORANGE -> Res.string.player_subtitle_color_orange
        PlayerSubtitleTextColor.RED -> Res.string.player_subtitle_color_red
        PlayerSubtitleTextColor.PINK -> Res.string.player_subtitle_color_pink
        PlayerSubtitleTextColor.PURPLE -> Res.string.player_subtitle_color_purple
        PlayerSubtitleTextColor.BLUE -> Res.string.player_subtitle_color_blue
    },
)

@Composable
fun PlayerSubtitleBackground.label(): String = stringResource(
    when (this) {
        PlayerSubtitleBackground.NONE -> Res.string.player_subtitle_background_none
        PlayerSubtitleBackground.TRANSLUCENT -> Res.string.player_subtitle_background_translucent
        PlayerSubtitleBackground.SOLID -> Res.string.player_subtitle_background_solid
    },
)

fun PlayerSubtitleBackground.icon(): ImageVector = when (this) {
    PlayerSubtitleBackground.NONE -> Icons.Filled.FormatColorReset
    PlayerSubtitleBackground.TRANSLUCENT -> Icons.Filled.Opacity
    PlayerSubtitleBackground.SOLID -> Icons.Filled.Square
}

@Composable
fun PlayerSubtitleEdge.label(): String = stringResource(
    when (this) {
        PlayerSubtitleEdge.NONE -> Res.string.player_subtitle_edge_none
        PlayerSubtitleEdge.OUTLINE -> Res.string.player_subtitle_edge_outline
        PlayerSubtitleEdge.SHADOW -> Res.string.player_subtitle_edge_shadow
    },
)

fun PlayerSubtitleEdge.icon(): ImageVector = when (this) {
    PlayerSubtitleEdge.NONE -> Icons.Filled.Block
    PlayerSubtitleEdge.OUTLINE -> Icons.Filled.Title
    PlayerSubtitleEdge.SHADOW -> Icons.Filled.Layers
}
