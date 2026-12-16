package su.afk.yummy.tv.feature.watchlater.navigator

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator

class WatchLaterNavigator() : IWatchLaterNavigator {
    override fun getWatchLaterDest(): NavKey = WatchLaterDestination
}
