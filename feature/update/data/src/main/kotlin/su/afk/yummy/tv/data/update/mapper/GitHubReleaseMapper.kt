package su.afk.yummy.tv.data.update.mapper

import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.utils.PRERELEASE_VERSION_SUFFIX

private const val TAG_PREFIX = "v"

/** Длина даты `yyyy-MM-dd` в начале ISO-времени `published_at` (`2026-09-20T12:00:00Z`). */
private const val ISO_DATE_LENGTH = 10

/**
 * Релиз без приложенного APK установить нельзя, поэтому такой релиз (как и черновик) маппится
 * в null — для вызывающего это «обновления нет».
 *
 * Все релизы публикуются с тегом `v<версия>`. Принадлежность к бете определяется исключительно
 * флагом `prerelease` на GitHub: у pre-release версия получает суффикс `-beta` (`1.32-beta`),
 * чтобы стабильная той же версии (`1.32`) считалась новее.
 */
internal fun GitHubReleaseDto.toDomain(): AppRelease? {
    if (draft) return null
    val apkUrl = (assets.firstOrNull { it.browserDownloadUrl.endsWith(".apk", ignoreCase = true) } ?: assets.firstOrNull())
        ?.browserDownloadUrl
        ?: return null
    return AppRelease(
        version = domainVersion(),
        changelog = body.orEmpty(),
        apkUrl = apkUrl,
        isPrerelease = prerelease,
    )
}

/** Список изменений релиза для истории версий; APK не требуется, черновик маппится в null. */
internal fun GitHubReleaseDto.toReleaseNotes(): AppReleaseNotes? {
    if (draft) return null
    return AppReleaseNotes(
        version = domainVersion(),
        publishedDate = publishedAt?.takeIf { it.length >= ISO_DATE_LENGTH }?.take(ISO_DATE_LENGTH),
        changelog = body.orEmpty(),
        isPrerelease = prerelease,
    )
}

private fun GitHubReleaseDto.domainVersion(): String {
    val version = tagName.removePrefix(TAG_PREFIX)
    return if (prerelease && '-' !in version) version + PRERELEASE_VERSION_SUFFIX else version
}
