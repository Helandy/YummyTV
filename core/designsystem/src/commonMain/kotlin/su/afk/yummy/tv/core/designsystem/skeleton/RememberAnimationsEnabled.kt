package su.afk.yummy.tv.core.designsystem.skeleton

import androidx.compose.runtime.Composable

/**
 * `false`, если в системе отключены анимации или включён режим энергосбережения:
 * бесконечные анимации (скелетоны, сезонные украшения) в нём не крутим.
 */
@Composable
expect fun rememberAnimationsEnabled(): Boolean
