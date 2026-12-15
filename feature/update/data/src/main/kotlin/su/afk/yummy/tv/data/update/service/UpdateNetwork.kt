package su.afk.yummy.tv.data.update.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.supervisorScope
import su.afk.yummy.tv.data.update.utils.canPrefetchUpdate

internal class UpdateNetwork @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    @Suppress("DEPRECATION")
    fun allowed(): Boolean {
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        val roaming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
        } else {
            manager.getNetworkInfo(network)?.isRoaming ?: return false
        }
        return canPrefetchUpdate(
            metered = manager.isActiveNetworkMetered,
            unmeteredCapability = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            roaming = roaming,
        )
    }

    // WorkManager не позволяет одновременно задать UNMETERED и NOT_ROAMING.
    suspend fun <T> whileAllowed(block: suspend () -> T): T? = supervisorScope {
        val task = async(start = CoroutineStart.LAZY) { if (allowed()) block() else null }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (!allowed()) task.cancel()
            }

            override fun onLost(network: Network) {
                task.cancel()
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        try {
            task.await()
        } catch (e: CancellationException) {
            if (!isActive) throw e
            null
        } finally {
            manager.unregisterNetworkCallback(callback)
        }
    }
}
