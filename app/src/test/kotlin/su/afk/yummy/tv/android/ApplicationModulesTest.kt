package su.afk.yummy.tv.android

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.feature.main.mobile.navigation.MobileNavigationHolder
import su.afk.yummy.tv.feature.main.navigation.TvNavigationHolder

class ApplicationModulesTest {
    @Test
    fun navigationGraphsResolveWithoutOverridingBindings() {
        val app = koinApplication {
            allowOverride(false)
            modules(applicationModules())
        }
        try {
            assertEquals(24, app.koin.get<MobileNavigationHolder>().registrars.size)
            assertEquals(17, app.koin.get<TvNavigationHolder>().registrars.size)
        } finally {
            app.close()
        }
    }
}
