package su.afk.yummy.tv.core.storage.watchprogress

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object WatchProgressBackupSnapshot {
    const val LEGACY_VERSION = 1
    const val CURRENT_VERSION = 2
    const val MAX_ENTRIES_PER_OWNER = 100
    const val MAX_TOTAL_ENTRIES = 500
    const val MAX_TOTAL_SUPPRESSIONS = 500

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    suspend fun build(dao: WatchProgressDao): String {
        val entries = mutableListOf<WatchProgressEntry>()
        val suppressions = mutableListOf<ContinueWatchingSuppressionEntry>()
        for (ownerId in dao.backupOwnerIds()) {
            val remaining = MAX_TOTAL_ENTRIES - entries.size
            if (remaining <= 0) break
            val ownedEntries = dao.latestForBackup(ownerId, limit = minOf(MAX_ENTRIES_PER_OWNER, remaining))
            if (ownedEntries.isNotEmpty()) {
                entries += ownedEntries
                val remainingSuppressions = MAX_TOTAL_SUPPRESSIONS - suppressions.size
                if (remainingSuppressions > 0) {
                    suppressions += dao.suppressionsFor(ownedEntries.map { it.animeId }.distinct(), ownerId)
                        .take(remainingSuppressions)
                }
            }
        }
        return json.encodeToString(Snapshot(CURRENT_VERSION, entries, suppressions))
    }

    suspend fun restore(
        payload: String,
        dao: WatchProgressDao,
        legacyOwnerId: suspend () -> Int,
    ) {
        val snapshot = json.decodeFromString<Snapshot>(payload)
        if (snapshot.version != LEGACY_VERSION && snapshot.version != CURRENT_VERSION) return
        if (snapshot.entries.size > MAX_TOTAL_ENTRIES || snapshot.suppressions.size > MAX_TOTAL_SUPPRESSIONS) return

        val resolvedLegacyOwner = if (snapshot.version == LEGACY_VERSION) {
            legacyOwnerId().coerceAtLeast(0)
        } else {
            0
        }
        val entries = if (snapshot.version == LEGACY_VERSION && resolvedLegacyOwner > 0) {
            snapshot.entries.map { if (it.ownerId == 0) it.copy(ownerId = resolvedLegacyOwner) else it }
        } else {
            snapshot.entries
        }
        val suppressions = if (snapshot.version == LEGACY_VERSION && resolvedLegacyOwner > 0) {
            snapshot.suppressions.map { if (it.ownerId == 0) it.copy(ownerId = resolvedLegacyOwner) else it }
        } else {
            snapshot.suppressions
        }

        for (entry in entries) {
            val local = dao.get(entry.animeId, entry.episode, entry.ownerId)
            if (local == null || local.updatedAt < entry.updatedAt) dao.save(entry)
        }
        val idsByOwner = entries.groupBy { it.ownerId }
        for ((ownerId, ownedEntries) in idsByOwner) {
            val ids = ownedEntries.map { it.animeId }.toSet()
            val local = dao.suppressionsFor(ids.toList(), ownerId).associateBy { it.animeId }
            for (entry in suppressions) {
                val previous = local[entry.animeId]
                val isNewer = previous == null || previous.suppressedAt < entry.suppressedAt
                if (entry.ownerId == ownerId && entry.animeId in ids && isNewer) {
                    dao.saveSuppression(entry)
                }
            }
        }
    }

    @Serializable
    data class Snapshot(
        val version: Int,
        val entries: List<WatchProgressEntry>,
        val suppressions: List<ContinueWatchingSuppressionEntry>,
    )
}
