package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Компактный набор векторных иконок (24dp) для Desktop-навигации и действий без зависимости
 * от тяжёлого material-icons-extended и без Unicode-заглушек.
 */
object DesktopIcons {
    val Menu: ImageVector by lazy {
        desktopStrokeIcon("Menu") {
            moveTo(4f, 7f)
            horizontalLineTo(20f)
            moveTo(4f, 12f)
            horizontalLineTo(20f)
            moveTo(4f, 17f)
            horizontalLineTo(20f)
        }
    }

    val Home: ImageVector by lazy {
        desktopStrokeIcon("Home") {
            moveTo(3f, 10.5f)
            lineTo(12f, 3f)
            lineTo(21f, 10.5f)
            moveTo(5f, 9.5f)
            verticalLineTo(20f)
            horizontalLineTo(19f)
            verticalLineTo(9.5f)
            moveTo(9.5f, 20f)
            verticalLineTo(14f)
            horizontalLineTo(14.5f)
            verticalLineTo(20f)
        }
    }

    val CatalogGrid: ImageVector by lazy {
        desktopStrokeIcon("CatalogGrid") {
            moveTo(4f, 4f)
            horizontalLineTo(10f)
            verticalLineTo(10f)
            horizontalLineTo(4f)
            close()
            moveTo(14f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(10f)
            horizontalLineTo(14f)
            close()
            moveTo(4f, 14f)
            horizontalLineTo(10f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(14f, 14f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(14f)
            close()
        }
    }

    val Search: ImageVector by lazy {
        desktopStrokeIcon("Search") {
            moveTo(11f, 4f)
            arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
            moveTo(16.2f, 16.2f)
            lineTo(20.5f, 20.5f)
        }
    }

    val Schedule: ImageVector by lazy {
        desktopStrokeIcon("Schedule") {
            moveTo(4f, 6f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(4f, 10f)
            horizontalLineTo(20f)
            moveTo(8f, 3f)
            verticalLineTo(6f)
            moveTo(16f, 3f)
            verticalLineTo(6f)
        }
    }

    val Collections: ImageVector by lazy {
        desktopStrokeIcon("Collections") {
            moveTo(5f, 4f)
            horizontalLineTo(19f)
            verticalLineTo(20f)
            horizontalLineTo(5f)
            close()
            moveTo(9f, 4f)
            verticalLineTo(11f)
            lineTo(12f, 9f)
            lineTo(15f, 11f)
            verticalLineTo(4f)
        }
    }

    val Library: ImageVector by lazy {
        desktopStrokeIcon("Library") {
            moveTo(4f, 7f)
            horizontalLineTo(6f)
            moveTo(9f, 7f)
            horizontalLineTo(20f)
            moveTo(4f, 12f)
            horizontalLineTo(6f)
            moveTo(9f, 12f)
            horizontalLineTo(20f)
            moveTo(4f, 17f)
            horizontalLineTo(6f)
            moveTo(9f, 17f)
            horizontalLineTo(20f)
        }
    }

    val WatchLater: ImageVector by lazy {
        desktopStrokeIcon("WatchLater") {
            moveTo(6f, 4f)
            horizontalLineTo(18f)
            verticalLineTo(20f)
            lineTo(12f, 15.8f)
            lineTo(6f, 20f)
            close()
        }
    }

    val History: ImageVector by lazy {
        desktopStrokeIcon("History") {
            moveTo(12f, 4f)
            arcTo(8f, 8f, 0f, true, true, 4.5f, 14.8f)
            moveTo(12f, 8f)
            verticalLineTo(12.5f)
            lineTo(15.5f, 14.5f)
        }
    }

    val Downloads: ImageVector by lazy {
        desktopStrokeIcon("Downloads") {
            moveTo(12f, 4f)
            verticalLineTo(15f)
            moveTo(7.5f, 10.5f)
            lineTo(12f, 15f)
            lineTo(16.5f, 10.5f)
            moveTo(4f, 19f)
            horizontalLineTo(20f)
        }
    }

    val Player: ImageVector by lazy {
        desktopStrokeIcon("Player") {
            moveTo(7f, 5f)
            lineTo(19f, 12f)
            lineTo(7f, 19f)
            close()
        }
    }

    val PlayFilled: ImageVector by lazy {
        desktopFilledIcon("PlayFilled") {
            moveTo(7f, 5f)
            lineTo(19.5f, 12f)
            lineTo(7f, 19f)
            close()
        }
    }

    val PauseFilled: ImageVector by lazy {
        desktopFilledIcon("PauseFilled") {
            moveTo(6f, 5f)
            horizontalLineTo(10f)
            verticalLineTo(19f)
            horizontalLineTo(6f)
            close()
            moveTo(14f, 5f)
            horizontalLineTo(18f)
            verticalLineTo(19f)
            horizontalLineTo(14f)
            close()
        }
    }

    val Account: ImageVector by lazy {
        desktopStrokeIcon("Account") {
            moveTo(12f, 4f)
            arcTo(4f, 4f, 0f, true, true, 11.99f, 4f)
            moveTo(4.5f, 20f)
            curveTo(4.5f, 16.2f, 7.8f, 14f, 12f, 14f)
            curveTo(16.2f, 14f, 19.5f, 16.2f, 19.5f, 20f)
        }
    }

    val Settings: ImageVector by lazy {
        desktopStrokeIcon("Settings") {
            moveTo(12f, 8.5f)
            arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 8.5f)
            moveTo(12f, 3f)
            verticalLineTo(5.5f)
            moveTo(12f, 18.5f)
            verticalLineTo(21f)
            moveTo(3f, 12f)
            horizontalLineTo(5.5f)
            moveTo(18.5f, 12f)
            horizontalLineTo(21f)
            moveTo(5.6f, 5.6f)
            lineTo(7.4f, 7.4f)
            moveTo(16.6f, 16.6f)
            lineTo(18.4f, 18.4f)
            moveTo(18.4f, 5.6f)
            lineTo(16.6f, 7.4f)
            moveTo(7.4f, 16.6f)
            lineTo(5.6f, 18.4f)
        }
    }

    val Back: ImageVector by lazy {
        desktopStrokeIcon("Back") {
            moveTo(19f, 12f)
            horizontalLineTo(5f)
            moveTo(11f, 6f)
            lineTo(5f, 12f)
            lineTo(11f, 18f)
        }
    }

    val Refresh: ImageVector by lazy {
        desktopStrokeIcon("Refresh") {
            moveTo(20f, 12f)
            arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
            moveTo(18f, 3f)
            verticalLineTo(7f)
            horizontalLineTo(14f)
        }
    }

    val Theme: ImageVector by lazy {
        desktopStrokeIcon("Theme") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 3.5f)
            verticalLineTo(20.5f)
        }
    }

    val OpenExternal: ImageVector by lazy {
        desktopStrokeIcon("OpenExternal") {
            moveTo(14f, 5f)
            horizontalLineTo(19f)
            verticalLineTo(10f)
            moveTo(10f, 14f)
            lineTo(19f, 5f)
            moveTo(19f, 14f)
            verticalLineTo(19f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(10f)
        }
    }

    val Clear: ImageVector by lazy {
        desktopStrokeIcon("Clear") {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }

    val Views: ImageVector by lazy {
        desktopStrokeIcon("Views") {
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

    val Like: ImageVector get() = DesktopExtraIcons.Like
    val Heart: ImageVector get() = DesktopExtraIcons.Heart
    val HeartFilled: ImageVector get() = DesktopExtraIcons.HeartFilled
    val Dice: ImageVector get() = DesktopExtraIcons.Dice
    val Delete: ImageVector get() = DesktopExtraIcons.Delete
    val MoreHoriz: ImageVector get() = DesktopExtraIcons.MoreHoriz
    val Copy: ImageVector get() = DesktopExtraIcons.Copy
    val Check: ImageVector get() = DesktopExtraIcons.Check
    val Flag: ImageVector get() = DesktopExtraIcons.Flag
    val ChevronLeft: ImageVector get() = DesktopExtraIcons.ChevronLeft
    val ChevronRight: ImageVector get() = DesktopExtraIcons.ChevronRight
    val ChevronDown: ImageVector get() = DesktopExtraIcons.ChevronDown
    val Article: ImageVector get() = DesktopExtraIcons.Article
    val Video: ImageVector get() = DesktopExtraIcons.Video
    val Chat: ImageVector get() = DesktopExtraIcons.Chat
    val Star: ImageVector get() = DesktopExtraIcons.Star
    val Users: ImageVector get() = DesktopExtraIcons.Users
    val Book: ImageVector get() = DesktopExtraIcons.Book
    val Info: ImageVector get() = DesktopExtraIcons.Info
    val Palette: ImageVector get() = DesktopExtraIcons.Palette
    val Sliders: ImageVector get() = DesktopExtraIcons.Sliders
    val Storage: ImageVector get() = DesktopExtraIcons.Storage
    val Bell: ImageVector get() = DesktopExtraIcons.Bell
    val Code: ImageVector get() = DesktopExtraIcons.Code
    val Folder: ImageVector get() = DesktopExtraIcons.Folder
    val Episodes: ImageVector get() = DesktopExtraIcons.Episodes
}
