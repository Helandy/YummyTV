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
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun filledIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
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

    val CatalogGrid: ImageVector by lazy {
        strokeIcon("CatalogGrid") {
            moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
            moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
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

    val Collections: ImageVector by lazy {
        strokeIcon("Collections") {
            moveTo(5f, 4f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
            moveTo(9f, 4f); verticalLineTo(11f); lineTo(12f, 9f); lineTo(15f, 11f); verticalLineTo(4f)
        }
    }

    val Library: ImageVector by lazy {
        strokeIcon("Library") {
            moveTo(4f, 7f); horizontalLineTo(6f)
            moveTo(9f, 7f); horizontalLineTo(20f)
            moveTo(4f, 12f); horizontalLineTo(6f)
            moveTo(9f, 12f); horizontalLineTo(20f)
            moveTo(4f, 17f); horizontalLineTo(6f)
            moveTo(9f, 17f); horizontalLineTo(20f)
        }
    }

    val WatchLater: ImageVector by lazy {
        strokeIcon("WatchLater") {
            moveTo(6f, 4f); horizontalLineTo(18f); verticalLineTo(20f); lineTo(12f, 15.8f); lineTo(6f, 20f); close()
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

    val PlayFilled: ImageVector by lazy {
        filledIcon("PlayFilled") {
            moveTo(7f, 5f); lineTo(19.5f, 12f); lineTo(7f, 19f); close()
        }
    }

    val PauseFilled: ImageVector by lazy {
        filledIcon("PauseFilled") {
            moveTo(6f, 5f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(6f); close()
            moveTo(14f, 5f); horizontalLineTo(18f); verticalLineTo(19f); horizontalLineTo(14f); close()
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

    val Views: ImageVector by lazy {
        strokeIcon("Views") {
            moveTo(2.5f, 12f)
            curveTo(4.8f, 7.5f, 8.2f, 5.5f, 12f, 5.5f)
            curveTo(15.8f, 5.5f, 19.2f, 7.5f, 21.5f, 12f)
            curveTo(19.2f, 16.5f, 15.8f, 18.5f, 12f, 18.5f)
            curveTo(8.2f, 18.5f, 4.8f, 16.5f, 2.5f, 12f)
            close()
            moveTo(12f, 9f)
            arcTo(3f, 3f, 0f, true, true, 11.99f, 9f)
        }
    }

    val Like: ImageVector by lazy {
        strokeIcon("Like") {
            moveTo(7f, 11f); verticalLineTo(20f); horizontalLineTo(4f); verticalLineTo(11f); close()
            moveTo(7f, 11f)
            lineTo(11.2f, 4.5f)
            curveTo(11.9f, 3.5f, 13.5f, 4f, 13.5f, 5.3f)
            verticalLineTo(9.5f)
            horizontalLineTo(18.5f)
            curveTo(19.8f, 9.5f, 20.6f, 10.7f, 20.2f, 12f)
            lineTo(18.4f, 18.3f)
            curveTo(18.1f, 19.3f, 17.2f, 20f, 16.1f, 20f)
            horizontalLineTo(7f)
        }
    }

    val Heart: ImageVector by lazy {
        strokeIcon("Heart") {
            moveTo(12f, 20f)
            lineTo(4.5f, 12.8f)
            curveTo(2.6f, 10.9f, 2.8f, 7.6f, 5f, 6f)
            curveTo(7f, 4.5f, 9.8f, 5.1f, 12f, 7.4f)
            curveTo(14.2f, 5.1f, 17f, 4.5f, 19f, 6f)
            curveTo(21.2f, 7.6f, 21.4f, 10.9f, 19.5f, 12.8f)
            close()
        }
    }

    val HeartFilled: ImageVector by lazy {
        filledIcon("HeartFilled") {
            moveTo(12f, 20.5f)
            lineTo(4.3f, 13f)
            curveTo(2.4f, 11f, 2.6f, 7.5f, 4.9f, 5.8f)
            curveTo(7f, 4.3f, 9.9f, 5f, 12f, 7.3f)
            curveTo(14.1f, 5f, 17f, 4.3f, 19.1f, 5.8f)
            curveTo(21.4f, 7.5f, 21.6f, 11f, 19.7f, 13f)
            close()
        }
    }

    val Dice: ImageVector by lazy {
        strokeIcon("Dice") {
            moveTo(4.5f, 4.5f); horizontalLineTo(19.5f); verticalLineTo(19.5f); horizontalLineTo(4.5f); close()
            moveTo(8.5f, 8.5f); horizontalLineTo(8.6f)
            moveTo(15.5f, 8.5f); horizontalLineTo(15.6f)
            moveTo(12f, 12f); horizontalLineTo(12.1f)
            moveTo(8.5f, 15.5f); horizontalLineTo(8.6f)
            moveTo(15.5f, 15.5f); horizontalLineTo(15.6f)
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("Delete") {
            moveTo(4f, 7f); horizontalLineTo(20f)
            moveTo(9f, 7f); verticalLineTo(4.5f); horizontalLineTo(15f); verticalLineTo(7f)
            moveTo(6.5f, 7f); verticalLineTo(19.5f); horizontalLineTo(17.5f); verticalLineTo(7f)
            moveTo(10f, 11f); verticalLineTo(16f)
            moveTo(14f, 11f); verticalLineTo(16f)
        }
    }

    val MoreHoriz: ImageVector by lazy {
        strokeIcon("MoreHoriz") {
            moveTo(6f, 12f); horizontalLineTo(6.1f)
            moveTo(12f, 12f); horizontalLineTo(12.1f)
            moveTo(18f, 12f); horizontalLineTo(18.1f)
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("Copy") {
            moveTo(9f, 9f); horizontalLineTo(19.5f); verticalLineTo(19.5f); horizontalLineTo(9f); close()
            moveTo(5.5f, 15f); horizontalLineTo(4.5f); verticalLineTo(4.5f); horizontalLineTo(15f); verticalLineTo(5.5f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
        }
    }

    val Flag: ImageVector by lazy {
        strokeIcon("Flag") {
            moveTo(6f, 20f); verticalLineTo(4.5f)
            moveTo(6f, 5f); horizontalLineTo(18f); lineTo(15.5f, 9.5f); lineTo(18f, 14f); horizontalLineTo(6f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("ChevronLeft") {
            moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
        }
    }

    val Article: ImageVector by lazy {
        strokeIcon("Article") {
            moveTo(5f, 4f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
            moveTo(8f, 9f); horizontalLineTo(16f)
            moveTo(8f, 13f); horizontalLineTo(16f)
            moveTo(8f, 17f); horizontalLineTo(13f)
        }
    }

    val Video: ImageVector by lazy {
        strokeIcon("Video") {
            moveTo(3.5f, 6.5f); horizontalLineTo(15.5f); verticalLineTo(17.5f); horizontalLineTo(3.5f); close()
            moveTo(15.5f, 10f); lineTo(20.5f, 7.5f); verticalLineTo(16.5f); lineTo(15.5f, 14f)
        }
    }

    val Chat: ImageVector by lazy {
        strokeIcon("Chat") {
            moveTo(4f, 5.5f); horizontalLineTo(20f); verticalLineTo(16.5f); horizontalLineTo(9f); lineTo(4f, 20f); close()
            moveTo(8f, 10f); horizontalLineTo(16f)
            moveTo(8f, 13f); horizontalLineTo(13f)
        }
    }

    val Star: ImageVector by lazy {
        strokeIcon("Star") {
            moveTo(12f, 3.5f)
            lineTo(14.7f, 9f)
            lineTo(20.7f, 9.9f)
            lineTo(16.3f, 14.1f)
            lineTo(17.4f, 20.1f)
            lineTo(12f, 17.2f)
            lineTo(6.6f, 20.1f)
            lineTo(7.7f, 14.1f)
            lineTo(3.3f, 9.9f)
            lineTo(9.3f, 9f)
            close()
        }
    }

    val Users: ImageVector by lazy {
        strokeIcon("Users") {
            moveTo(9f, 5.5f); arcTo(3f, 3f, 0f, true, true, 8.99f, 5.5f)
            moveTo(3.5f, 19.5f); curveTo(3.5f, 16.2f, 6f, 14.5f, 9f, 14.5f); curveTo(12f, 14.5f, 14.5f, 16.2f, 14.5f, 19.5f)
            moveTo(16.5f, 7f); arcTo(2.5f, 2.5f, 0f, true, true, 16.49f, 7f)
            moveTo(15.5f, 14.8f); curveTo(18f, 15.2f, 20.5f, 16.7f, 20.5f, 19.5f)
        }
    }

    val Book: ImageVector by lazy {
        strokeIcon("Book") {
            moveTo(4f, 5f); horizontalLineTo(10.5f); curveTo(11.4f, 5f, 12f, 5.6f, 12f, 6.5f); verticalLineTo(19f); horizontalLineTo(4f); close()
            moveTo(20f, 5f); horizontalLineTo(13.5f); curveTo(12.6f, 5f, 12f, 5.6f, 12f, 6.5f); verticalLineTo(19f); horizontalLineTo(20f); close()
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("Info") {
            moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 11f); verticalLineTo(16.5f)
            moveTo(12f, 8f); verticalLineTo(8.2f)
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("Palette") {
            moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(8.5f, 9.5f); horizontalLineTo(8.6f)
            moveTo(12f, 7.5f); horizontalLineTo(12.1f)
            moveTo(15.5f, 9.5f); horizontalLineTo(15.6f)
            moveTo(15f, 14.5f); horizontalLineTo(15.1f)
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            moveTo(4f, 7f); horizontalLineTo(20f)
            moveTo(4f, 12f); horizontalLineTo(20f)
            moveTo(4f, 17f); horizontalLineTo(20f)
            moveTo(9f, 5f); verticalLineTo(9f)
            moveTo(15f, 10f); verticalLineTo(14f)
            moveTo(11f, 15f); verticalLineTo(19f)
        }
    }

    val Storage: ImageVector by lazy {
        strokeIcon("Storage") {
            moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(10.5f); horizontalLineTo(4f); close()
            moveTo(4f, 13.5f); horizontalLineTo(20f); verticalLineTo(18f); horizontalLineTo(4f); close()
            moveTo(7.5f, 8.25f); horizontalLineTo(7.6f)
            moveTo(7.5f, 15.75f); horizontalLineTo(7.6f)
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            moveTo(6f, 15.5f); verticalLineTo(10.5f); curveTo(6f, 7.2f, 8.7f, 4.5f, 12f, 4.5f); curveTo(15.3f, 4.5f, 18f, 7.2f, 18f, 10.5f); verticalLineTo(15.5f)
            moveTo(4.5f, 15.5f); horizontalLineTo(19.5f)
            moveTo(10f, 18.5f); curveTo(10.5f, 19.5f, 13.5f, 19.5f, 14f, 18.5f)
        }
    }

    val Code: ImageVector by lazy {
        strokeIcon("Code") {
            moveTo(8.5f, 7.5f); lineTo(4f, 12f); lineTo(8.5f, 16.5f)
            moveTo(15.5f, 7.5f); lineTo(20f, 12f); lineTo(15.5f, 16.5f)
            moveTo(13.5f, 5.5f); lineTo(10.5f, 18.5f)
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("Folder") {
            moveTo(3.5f, 6f); horizontalLineTo(9.5f); lineTo(11.5f, 8f); horizontalLineTo(20.5f); verticalLineTo(18.5f); horizontalLineTo(3.5f); close()
        }
    }

    val Episodes: ImageVector by lazy {
        strokeIcon("Episodes") {
            moveTo(4f, 6f); horizontalLineTo(15f); verticalLineTo(18f); horizontalLineTo(4f); close()
            moveTo(18f, 8f); horizontalLineTo(20f); verticalLineTo(16f); horizontalLineTo(18f)
            moveTo(8f, 10f); lineTo(12f, 12f); lineTo(8f, 14f); close()
        }
    }
}
