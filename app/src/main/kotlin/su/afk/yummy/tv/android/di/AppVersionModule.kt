package su.afk.yummy.tv.android.di

import android.content.Context

/**
 * Имя версии установленного APK. Живёт в app: это свойство самого приложения, а не какой-либо
 * фичи — потребители (проверка обновлений, EOL-чек) получают его через ``.
 */

object AppVersionModule {

    fun provideVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
}
