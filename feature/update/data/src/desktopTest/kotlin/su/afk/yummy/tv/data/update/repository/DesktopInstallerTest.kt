package su.afk.yummy.tv.data.update.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopInstallerTest {
    @Test
    fun selectsPlatformAndArchitectureFromProjectAssets() {
        val base = "https://github.com/Helandy/YummyTV/releases/download/v1/"
        val assets = listOf("app.apk", "app-x64.dmg", "app-arm64.dmg", "app.msi", "app.deb").map { base + it }
        assertEquals(assets[2], desktopInstaller(assets, "Mac OS X", "aarch64"))
        assertEquals(assets[1], desktopInstaller(assets, "Mac OS X", "x86_64"))
        assertEquals(assets[3], desktopInstaller(assets, "Windows 11", "amd64"))
        assertEquals(assets[4], desktopInstaller(assets, "Linux", "amd64"))
        assertNull(
            desktopInstaller(
                listOf(assets.first(), assets.last().replace("github.com", "example.org")),
                "Linux",
                "amd64",
            ),
        )
    }
}
