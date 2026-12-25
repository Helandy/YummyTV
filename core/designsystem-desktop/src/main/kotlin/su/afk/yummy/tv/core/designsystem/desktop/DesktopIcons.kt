package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Компактный набор векторных иконок (24dp) для Desktop-навигации и действий без зависимости
 * от тяжёлого material-icons-extended и без Unicode-заглушек.
 */
object DesktopIcons {
    private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    val Menu: ImageVector by lazy {
        strokeIcon("Menu") {
            moveTo(4f, 7f); horizontalLineTo(20f)
            moveTo(4f, 12f); horizontalLineTo(20f)
            moveTo(4f, 17f); horizontalLineTo(20f)
        }
    }

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
            moveTo(5f, 9.5f); verticalLineTo(20f); horizontalLineTo(19f); verticalLineTo(9.5f)
            moveTo(9.5f, 20f); verticalLineTo(14f); horizontalLineTo(14.5f); verticalLineTo(20f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(11f, 4f)
            arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
            moveTo(16.2f, 16.2f); lineTo(20.5f, 20.5f)
        }
    }

    val Schedule: ImageVector by lazy {
        strokeIcon("Schedule") {
            moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(4f, 10f); horizontalLineTo(20f)
            moveTo(8f, 3f); verticalLineTo(6f)
            moveTo(16f, 3f); verticalLineTo(6f)
        }
    }

    val Library: ImageVector by lazy {
        strokeIcon("Library") {
            moveTo(5f, 4f); horizontalLineTo(19f); verticalLineTo(20f); lineTo(12f, 15.5f); lineTo(5f, 20f); close()
        }
    }

    val History: ImageVector by lazy {
        strokeIcon("History") {
            moveTo(12f, 4f)
            arcTo(8f, 8f, 0f, true, true, 4.5f, 14.8f)
            moveTo(12f, 8f); verticalLineTo(12.5f); lineTo(15.5f, 14.5f)
        }
    }

    val Downloads: ImageVector by lazy {
        strokeIcon("Downloads") {
            moveTo(12f, 4f); verticalLineTo(15f)
            moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
            moveTo(4f, 19f); horizontalLineTo(20f)
        }
    }

    val Player: ImageVector by lazy {
        strokeIcon("Player") {
            moveTo(7f, 5f); lineTo(19f, 12f); lineTo(7f, 19f); close()
        }
    }

    val Account: ImageVector by lazy {
        strokeIcon("Account") {
            moveTo(12f, 4f)
            arcTo(4f, 4f, 0f, true, true, 11.99f, 4f)
            moveTo(4.5f, 20f)
            curveTo(4.5f, 16.2f, 7.8f, 14f, 12f, 14f)
            curveTo(16.2f, 14f, 19.5f, 16.2f, 19.5f, 20f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            moveTo(12f, 8.5f)
            arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 8.5f)
            moveTo(12f, 3f); verticalLineTo(5.5f)
            moveTo(12f, 18.5f); verticalLineTo(21f)
            moveTo(3f, 12f); horizontalLineTo(5.5f)
            moveTo(18.5f, 12f); horizontalLineTo(21f)
            moveTo(5.6f, 5.6f); lineTo(7.4f, 7.4f)
            moveTo(16.6f, 16.6f); lineTo(18.4f, 18.4f)
            moveTo(18.4f, 5.6f); lineTo(16.6f, 7.4f)
            moveTo(7.4f, 16.6f); lineTo(5.6f, 18.4f)
        }
    }

    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            moveTo(19f, 12f); horizontalLineTo(5f)
            moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            moveTo(20f, 12f)
            arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
            moveTo(18f, 3f); verticalLineTo(7f); horizontalLineTo(14f)
        }
    }

    val Theme: ImageVector by lazy {
        strokeIcon("Theme") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 3.5f); verticalLineTo(20.5f)
        }
    }

    val OpenExternal: ImageVector by lazy {
        strokeIcon("OpenExternal") {
            moveTo(14f, 5f); horizontalLineTo(19f); verticalLineTo(10f)
            moveTo(10f, 14f); lineTo(19f, 5f)
            moveTo(19f, 14f); verticalLineTo(19f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(10f)
        }
    }

    val Clear: ImageVector by lazy {
        strokeIcon("Clear") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }
}
