package su.afk.yummy.tv.feature.glossary.navigator

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator

class GlossaryNavigator() : IGlossaryNavigator {
    override fun getGlossaryDest(): NavKey = GlossaryDestination
}
