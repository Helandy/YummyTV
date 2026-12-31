package su.afk.yummy.tv.core.tv

/** Files can be shared by multiple TvProvider rows; do not release them until the last row changes. */
internal class ActivePreviewArtwork(initial: Map<Long, String?>) {
    private val rows = initial.toMutableMap()
    private val inserted = mutableSetOf<String>()

    fun replace(
        rowId: Long,
        artworkName: String?,
    ) {
        rows[rowId] = artworkName
    }
    fun addInserted(artworkName: String?) {
        if (artworkName != null) inserted.add(artworkName)
    }
    fun protectedNames(): Set<String> = rows.values.filterNotNull().toSet() + inserted
}

/** Keep every old row if anything failed, otherwise remove obsolete rows and duplicates by row ID. */
internal fun obsoletePreviewRows(
    existingIds: List<Long>,
    keptIds: Set<Long>,
    allWritten: Boolean,
): List<Long> = if (allWritten) existingIds.filterNot { it in keptIds } else emptyList()
