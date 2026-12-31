package su.afk.yummy.tv.data.update.utils

import su.afk.yummy.tv.domain.update.utils.PRERELEASE_VERSION_SUFFIX

/**
 * Проверяет, соответствует ли `versionName` из APK целевой версии релиза.
 * Для бета-релизов (`prerelease = true`) маппер добавляет суффикс `-beta`, тогда как
 * `versionName` внутри APK не содержит этого суффикса (например, `2.1` для `2.1-beta`).
 */
internal fun matchesReleaseVersion(
    apkVersionName: String?,
    releaseVersion: String,
): Boolean {
    val actual = apkVersionName?.trim() ?: return false
    if (actual == releaseVersion) return true
    return releaseVersion.endsWith(PRERELEASE_VERSION_SUFFIX) &&
        actual == releaseVersion.removeSuffix(PRERELEASE_VERSION_SUFFIX)
}
