package su.afk.yummy.tv.source.torrent.data.source

internal class DesktopTorrentMessages : TorrentMessages {
    override val sourceName = "Search torrent"
    override val pickTorrentTitle = "Choose a torrent"
    override val pickFileTitle = "Choose a file"
    override val cancel = "Cancel"
    override val stepSearching = "Querying sources…"
    override val stepFetchingFiles = "TorrServer is fetching the file list…"
    override val notConfigured = "Set the TorrServer address in Settings → Torrents"
    override val nothingFound = "Nothing found"
    override val searchFailed = "Search failed. Check the indexer address and your connection"
    override val serverFailed = "TorrServer did not respond. Check its address and that it is running"
    override val noVideoFiles = "No video files in this torrent"
    override val noPeers = "TorrServer could not find anyone sharing this torrent, so the file list did not arrive. " +
        "Retry or pick another torrent (the tracker may show seeders that are unreachable)."
    override val streamNotStarting = "The torrent did not start loading: no reachable peers. " +
        "Try another torrent or retry later."
    override val cancelled = "Torrent not chosen"
    override val retry = "Retry"
    override val hevcUnsupportedWarning = "No HEVC decoder on this device"
    override val inTorrServerBadge = "In TorrServer"
    override val subtitlesBadge = "Sub"

    override fun stepFetchingFilesPeers(
        activePeers: Int,
        totalPeers: Int,
        trackerSeeders: Int,
    ) =
        "TorrServer is fetching the file list…\nConnected: $activePeers of $totalPeers known peers\nPer tracker: $trackerSeeders seeders"

    override fun seedersText(seeders: Int) = if (seeders == 1) "1 seed" else "$seeders seeds"

    override fun fileSubtitle(sizeBytes: Long) = sizeText(sizeBytes)

    override fun sizeText(sizeBytes: Long) = when {
        sizeBytes <= 0 -> ""
        sizeBytes < 1_048_576 -> "${formatOneDecimal(sizeBytes / 1024.0)} KiB"
        sizeBytes < 1_073_741_824 -> "${formatOneDecimal(sizeBytes / 1_048_576.0)} MiB"
        else -> "${formatOneDecimal(sizeBytes / 1_073_741_824.0)} GiB"
    }

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * 10.0 + 0.5).toLong()
        return "${tenths / 10}.${tenths % 10}"
    }
}
