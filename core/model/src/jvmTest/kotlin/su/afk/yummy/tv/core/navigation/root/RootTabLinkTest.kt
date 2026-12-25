package su.afk.yummy.tv.core.navigation.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.deeplink.model.AppLink

class RootTabLinkTest {
    @Test
    fun onlyInternalHomeOpensRootTab() {
        assertEquals(RootTab.HOME, rootTabForLink(AppLink("yummytv", "home").appLinkHost))
        assertNull(rootTabForLink(AppLink("https", "home").appLinkHost))
        assertNull(rootTabForLink(AppLink("yummytv", "details").appLinkHost))
    }
}
