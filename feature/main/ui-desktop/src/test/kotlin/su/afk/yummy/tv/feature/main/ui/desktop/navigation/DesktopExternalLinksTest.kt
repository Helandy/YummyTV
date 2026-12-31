package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopExternalLinksTest {
    @Test
    fun acceptsOnlyKnownDestinations() {
        assertEquals(DesktopExternalLink.Continue(42), parseDesktopLink("yummytv://continue/42"))
        assertEquals(DesktopExternalLink.Title("one-piece"), parseDesktopLink("yummytv://title/one-piece"))
        listOf(
            "https://example.org/catalog/item/a",
            "yummytv://continue/0",
            "yummytv://title/a%2Fb",
            "yummytv://user@title/a",
        ).forEach { assertNull(parseDesktopLink(it)) }
    }
}
