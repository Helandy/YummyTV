package su.afk.yummy.tv.core.designsystem.theme

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.resources.Res
import su.afk.yummy.tv.core.designsystem.resources.palette_forest
import su.afk.yummy.tv.core.designsystem.resources.palette_gold
import su.afk.yummy.tv.core.designsystem.resources.palette_graphite
import su.afk.yummy.tv.core.designsystem.resources.palette_lavender
import su.afk.yummy.tv.core.designsystem.resources.palette_mint
import su.afk.yummy.tv.core.designsystem.resources.palette_ocean
import su.afk.yummy.tv.core.designsystem.resources.palette_ruby
import su.afk.yummy.tv.core.designsystem.resources.palette_sakura
import su.afk.yummy.tv.core.designsystem.resources.palette_sunset
import su.afk.yummy.tv.core.designsystem.resources.palette_warm_amber
import su.afk.yummy.tv.core.designsystem.resources.theme_amoled
import su.afk.yummy.tv.core.designsystem.resources.theme_dark
import su.afk.yummy.tv.core.designsystem.resources.theme_light
import su.afk.yummy.tv.core.designsystem.resources.theme_system
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

fun AppTheme.displayNameRes(): StringResource = when (this) {
    AppTheme.DYNAMIC, AppTheme.WARM_AMBER -> Res.string.palette_warm_amber
    AppTheme.SAKURA -> Res.string.palette_sakura
    AppTheme.MINT -> Res.string.palette_mint
    AppTheme.OCEAN -> Res.string.palette_ocean
    AppTheme.GRAPHITE -> Res.string.palette_graphite
    AppTheme.LAVENDER -> Res.string.palette_lavender
    AppTheme.RUBY -> Res.string.palette_ruby
    AppTheme.FOREST -> Res.string.palette_forest
    AppTheme.SUNSET -> Res.string.palette_sunset
    AppTheme.GOLD -> Res.string.palette_gold
}

fun BackgroundStyle.displayNameRes(): StringResource = when (this) {
    BackgroundStyle.SYSTEM -> Res.string.theme_system
    BackgroundStyle.DARK -> Res.string.theme_dark
    BackgroundStyle.AMOLED -> Res.string.theme_amoled
    BackgroundStyle.LIGHT -> Res.string.theme_light
}
