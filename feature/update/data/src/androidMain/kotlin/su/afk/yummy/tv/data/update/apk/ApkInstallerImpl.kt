package su.afk.yummy.tv.data.update.apk

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.data.update.R
import su.afk.yummy.tv.domain.update.model.UpdateInstallCancelledException
import su.afk.yummy.tv.domain.update.model.UpdatePermissionRequiredException
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ApkInstaller"

private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

private const val URI_GRANT_FLAGS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
        Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

internal class ApkInstallerImpl(
    private val context: Context,
    private val analyticsTracker: AnalyticsTracker,
) {

    suspend fun install(apkPath: String) = withContext(Dispatchers.IO) {
        val apkFile = File(apkPath)
        if (!canInstallPackages()) {
            runCatching {
                context.startActivity(unknownSourcesSettingsIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                analyticsTracker.log(TAG, it) { "Не удалось открыть настройки неизвестных источников" }
            }
            throw UpdatePermissionRequiredException(
                context.getString(R.string.update_install_unknown_sources_required),
            )
        }

        val packageInstaller = context.packageManager.packageInstaller
        abandonStaleSessions(packageInstaller)
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = packageInstaller.createSession(params)

        try {
            packageInstaller.openSession(sessionId).use { session ->
                session.openWrite("package", 0, apkFile.length()).use { output ->
                    apkFile.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }

                session.commitAndAwaitResult(sessionId)
            }
        } catch (e: ConfirmActivityNotFoundException) {
            // Прошивке нечем подтвердить сессию (Xiaomi HyperOS TV): отдаём APK её установщику напрямую.
            runCatching { packageInstaller.abandonSession(sessionId) }
            analyticsTracker.log(TAG, e.cause) {
                "Подтверждение сессии открыть нечем, открываем установщик через ACTION_VIEW"
            }
            if (!startLegacyInstaller(apkFile)) {
                throw IllegalStateException(context.getString(R.string.update_install_confirmation_error))
            }
            awaitReturnFromInstaller()
        } catch (e: Throwable) {
            // Брошенная сессия на старых Android блокирует следующую установку.
            runCatching { packageInstaller.abandonSession(sessionId) }
            throw e
        }
    }

    /** Незавершённые сессии прошлых попыток (отмена, падение) не должны копиться. */
    private fun abandonStaleSessions(packageInstaller: PackageInstaller) {
        runCatching {
            packageInstaller.mySessions.forEach { info ->
                runCatching { packageInstaller.abandonSession(info.sessionId) }
            }
        }
    }

    /** С API 26 разрешение выдаётся приложению, до него — глобальный переключатель «Неизвестные источники». */
    private fun canInstallPackages(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        @Suppress("DEPRECATION")
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 1
    }

    private fun unknownSourcesSettingsIntent(): Intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }

    private suspend fun PackageInstaller.Session.commitAndAwaitResult(sessionId: Int) {
        suspendCancellableCoroutine { continuation ->
            val action = "${context.packageName}.INSTALL_STATUS.$sessionId"
            val isReceiverRegistered = AtomicBoolean(true)
            val isConfirmShown = AtomicBoolean(false)

            fun unregisterReceiver(receiver: BroadcastReceiver) {
                if (isReceiverRegistered.compareAndSet(true, false)) {
                    runCatching { context.unregisterReceiver(receiver) }
                }
            }

            lateinit var receiver: BroadcastReceiver
            receiver = object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
                    analyticsTracker.log(TAG) {
                        "Статус установки=$status: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}"
                    }
                    when (status) {
                        PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                            if (!isConfirmShown.compareAndSet(false, true)) return
                            val confirmIntent = intent.confirmIntent()?.takeIf { it.isSafeToLaunch() }
                            if (confirmIntent == null) {
                                unregisterReceiver(this)
                                continuation.resumeWithException(
                                    IllegalStateException(
                                        context.getString(R.string.update_install_confirmation_error),
                                    ),
                                )
                                return
                            }

                            // Intent.removeFlags появился только в API 26: на Android 7 он падал NoSuchMethodError.
                            confirmIntent.flags =
                                (confirmIntent.flags or Intent.FLAG_ACTIVITY_NEW_TASK) and URI_GRANT_FLAGS.inv()
                            runCatching { startConfirmActivity(confirmIntent) }.onFailure { e ->
                                analyticsTracker.log(TAG, e) { "Не удалось открыть подтверждение установки" }
                                unregisterReceiver(this)
                                continuation.resumeWithException(
                                    e as? ConfirmActivityNotFoundException
                                        ?: IllegalStateException(
                                            context.getString(R.string.update_install_confirmation_error),
                                        ),
                                )
                            }
                        }

                        PackageInstaller.STATUS_SUCCESS -> {
                            unregisterReceiver(this)
                            continuation.resume(Unit)
                        }

                        else -> {
                            unregisterReceiver(this)
                            val message = intent.installErrorMessage(status)
                            continuation.resumeWithException(
                                if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                                    UpdateInstallCancelledException(message)
                                } else {
                                    IllegalStateException(message)
                                },
                            )
                        }
                    }
                }
            }

            registerReceiver(receiver, IntentFilter(action))
            continuation.invokeOnCancellation { unregisterReceiver(receiver) }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                Intent(action).setPackage(context.packageName),
                pendingIntentFlags(),
            )

            runCatching {
                commit(pendingIntent.intentSender)
            }.onFailure { e ->
                unregisterReceiver(receiver)
                continuation.resumeWithException(e)
            }
        }
    }

    /**
     * Открывает подтверждение сессии. Некоторые прошивки (Xiaomi HyperOS TV) указывают в нём
     * `com.android.packageinstaller`, где такого activity нет, а установщик у них свой: тогда ищем
     * системный обработчик того же действия. Не нашёлся — [ConfirmActivityNotFoundException].
     */
    private fun startConfirmActivity(confirmIntent: Intent) {
        try {
            context.startActivity(confirmIntent)
        } catch (e: ActivityNotFoundException) {
            val retryIntent = Intent(confirmIntent).setPackage(null)
            val target = retryIntent.findSystemActivity() ?: throw ConfirmActivityNotFoundException(e)
            analyticsTracker.log(TAG) {
                "Подтверждение установки не найдено в ${confirmIntent.`package`}, открываем ${target.packageName}"
            }
            try {
                context.startActivity(retryIntent.setComponent(target))
            } catch (retry: ActivityNotFoundException) {
                throw ConfirmActivityNotFoundException(retry)
            }
        }
    }

    /** Классическая установка: установщик прошивки сам читает APK через FileProvider. */
    private fun startLegacyInstaller(apkFile: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, UpdateApkFileProvider.authority(context.packageName), apkFile)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        val target = intent.findSystemActivity() ?: return@runCatching false
        context.startActivity(intent.setComponent(target))
        true
    }.getOrElse { e ->
        analyticsTracker.log(TAG, e) { "Не удалось открыть установщик через ACTION_VIEW" }
        false
    }

    /**
     * Результата от установщика при ACTION_VIEW нет. Ждём возврата в приложение: при успешной
     * установке процесс к этому времени уже перезапущен, значит, установку отменили.
     */
    private suspend fun awaitReturnFromInstaller(): Nothing {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val lifecycle = ProcessLifecycleOwner.get().lifecycle
                var hasLeft = false
                val observer = object : LifecycleEventObserver {
                    override fun onStateChanged(
                        source: LifecycleOwner,
                        event: Lifecycle.Event,
                    ) {
                        when (event) {
                            // Диалоговый установщик только ставит приложение на паузу, полноэкранный — ещё и останавливает.
                            Lifecycle.Event.ON_PAUSE -> hasLeft = true
                            Lifecycle.Event.ON_RESUME -> if (hasLeft) {
                                lifecycle.removeObserver(this)
                                if (continuation.isActive) continuation.resume(Unit)
                            }

                            else -> Unit
                        }
                    }
                }
                lifecycle.addObserver(observer)
                continuation.invokeOnCancellation { lifecycle.removeObserver(observer) }
            }
        }
        throw UpdateInstallCancelledException(context.getString(R.string.update_install_error_aborted))
    }

    /** Только предустановленные приложения: интент несёт сессию или APK, сторонним их не отдаём. */
    private fun Intent.findSystemActivity(): ComponentName? =
        context.packageManager.queryIntentActivities(this, PackageManager.MATCH_SYSTEM_ONLY)
            .asSequence()
            .mapNotNull { it.activityInfo }
            .firstOrNull { it.packageName != context.packageName }
            ?.let { ComponentName(it.packageName, it.name) }

    private fun registerReceiver(
        receiver: BroadcastReceiver,
        filter: IntentFilter,
    ) {
        // До API 33 флаг RECEIVER_NOT_EXPORTED не существует и обычный registerReceiver делает
        // приёмник доступным любому приложению; ContextCompat закрывает его собственным разрешением.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun Intent.installErrorMessage(status: Int): String {
        val message = getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        if (!message.isNullOrBlank()) return message

        return when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> context.getString(R.string.update_install_error_aborted)
            PackageInstaller.STATUS_FAILURE_BLOCKED -> context.getString(R.string.update_install_error_blocked)
            PackageInstaller.STATUS_FAILURE_CONFLICT -> context.getString(R.string.update_install_error_conflict)
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> context.getString(
                R.string.update_install_error_incompatible,
            )
            PackageInstaller.STATUS_FAILURE_INVALID -> context.getString(R.string.update_install_error_invalid)
            PackageInstaller.STATUS_FAILURE_STORAGE -> context.getString(R.string.update_install_error_storage)
            else -> context.getString(R.string.update_install_error_unknown)
        }
    }

    /** Подтверждение установки открывает системный установщик — собственные компоненты приложения не допускаем. */
    private fun Intent.isSafeToLaunch(): Boolean =
        component?.packageName != context.packageName && `package` != context.packageName

    private fun Intent.confirmIntent(): Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(Intent.EXTRA_INTENT)
    }

    private fun pendingIntentFlags(): Int {
        val base = PendingIntent.FLAG_UPDATE_CURRENT
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            base or PendingIntent.FLAG_MUTABLE
        } else {
            base
        }
    }

    /** Подтверждение сессии на прошивке открыть нечем — ни в указанном пакете, ни у системных приложений. */
    private class ConfirmActivityNotFoundException(cause: Throwable) : Exception(cause)
}
