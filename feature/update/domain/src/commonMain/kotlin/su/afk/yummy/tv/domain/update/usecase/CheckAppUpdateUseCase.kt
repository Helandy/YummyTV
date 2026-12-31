package su.afk.yummy.tv.domain.update.usecase

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.ReleasesUnavailableException
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.utils.isVersionNewer
import kotlin.time.Duration.Companion.seconds

/** Проверяет канал обновлений и возвращает релиз для показа, если предложение не отложено. */
class CheckAppUpdateUseCase(
    private val latest: GetLatestAppReleaseUseCase,
    private val prefetch: UpdatePrefetchRepository,
    private val current: String,
) {
    /** Сбрасывает отложенную загрузку после смены канала релизов. */
    suspend fun resetChannel() = prefetch.clear()

    suspend operator fun invoke(
        includePrerelease: Boolean,
        required: Boolean,
        manual: Boolean,
    ): AppRelease? {
        val release = try {
            withTimeoutOrNull(12.seconds) { latest(current, includePrerelease) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (release == null) {
            return resolveCachedRelease(includePrerelease)
        }
        if (!required && !isVersionNewer(current, release.version)) {
            prefetch.clear()
            return null
        }
        // Ошибка планировщика или кеша не должна скрывать предложение обновиться вручную.
        val deferred = try {
            prefetch.prepare(release, automatic = !manual && !required)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        return release.takeUnless { deferred }
    }

    private suspend fun resolveCachedRelease(includePrerelease: Boolean): AppRelease {
        val cached = prefetch.cachedRelease() ?: throw ReleasesUnavailableException()
        if ((!includePrerelease && cached.isPrerelease) || !isVersionNewer(current, cached.version)) {
            prefetch.clear()
            throw ReleasesUnavailableException()
        }
        return cached
    }
}
