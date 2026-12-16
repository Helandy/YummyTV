package su.afk.yummy.tv.data.update.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import su.afk.yummy.tv.data.update.service.UpdateDownloadRunner
import su.afk.yummy.tv.data.update.service.UpdateDownloadService
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder

internal fun createAndroidUpdateDownloadRepository(
    context: Context,
    stateHolder: UpdateDownloadStateHolder,
    runner: UpdateDownloadRunner,
): ServiceUpdateDownloadRepository = ServiceUpdateDownloadRepository(
    stateHolder = stateHolder,
    startService = { url ->
        val intent = Intent(context, UpdateDownloadService::class.java)
            .setAction(UpdateDownloadService.ACTION_START)
            .putExtra(UpdateDownloadService.EXTRA_URL, url)
        ContextCompat.startForegroundService(context, intent)
    },
    download = { runner.run(it) },
)
