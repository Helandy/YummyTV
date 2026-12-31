package su.afk.yummy.tv.core.tv

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.tvprovider.media.tv.Channel
import androidx.tvprovider.media.tv.TvContractCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.tv.api.TvChannelContent
import su.afk.yummy.tv.core.tv.artwork.TvArtworkStore

private const val PREFS_NAME = "tv_provider_prefs"
private const val KEY_CHANNEL_ID = "preview_channel_id"

// TvContractCompat.ProgramColumns constants are @RestrictTo — use raw column names instead.
private const val PROGRAM_COLUMN_TITLE = "title"
private const val PROGRAM_COLUMN_POSTER_ART_URI = "poster_art_uri"
private const val PROGRAM_COLUMN_WEIGHT = "weight"

private const val MAX_PROGRAMS = 20

internal class PreviewChannelManager(
    private val context: Context,
    private val artworkStore: TvArtworkStore,
) {
    private val resolver = context.contentResolver
    private val syncMutex = Mutex()
    private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    private val _browsableRequest = MutableSharedFlow<Long>(replay = 1)
    val browsableRequest: SharedFlow<Long> = _browsableRequest

    private val _isBrowsable = MutableStateFlow(false)
    val isBrowsable: StateFlow<Boolean> = _isBrowsable

    fun checkBrowsable(): Boolean {
        val channelId = prefs.getLong(KEY_CHANNEL_ID, -1L)
        return (channelId != -1L && isChannelBrowsable(channelId)).also { _isBrowsable.value = it }
    }

    fun requestBrowsable() {
        val channelId = getOrCreateChannel() ?: return
        _browsableRequest.tryEmit(channelId)
    }

    /** Serialize refreshes, keep blocking provider and image work off Default, and honour cancellation. */
    suspend fun syncNewContent(items: List<TvChannelContent>) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (items.isEmpty()) return@withLock
            // Do not create a channel or download artwork until the user adds it to the launcher.
            val channelId = prefs.getLong(KEY_CHANNEL_ID, -1L)
            if (channelId == -1L || !isChannelBrowsable(channelId)) return@withLock
            val channelUri = TvContractCompat.buildPreviewProgramsUriForChannel(channelId)
            // If reading fails, leave existing cards and their images intact.
            val existing = queryExistingPrograms(channelUri) ?: return@withLock
            // Track every row, including duplicate IDs: a file remains protected while any row uses it.
            val activeArtwork = ActivePreviewArtwork(
                existing.associate { it.rowId to artworkStore.localName(it.posterUri) },
            )
            val wanted = items.distinctBy { it.animeId }.take(MAX_PROGRAMS)
            val previousById = existing.associateBy { it.internalId }
            val keptRowIds = mutableSetOf<Long>()
            var allWritten = true
            wanted.forEachIndexed { index, item ->
                currentCoroutineContext().ensureActive()
                val written = writePreviewProgram(
                    channelId = channelId,
                    item = item,
                    weight = MAX_PROGRAMS - index,
                    old = previousById[item.animeId.toString()],
                    activeArtwork = activeArtwork,
                )
                if (written != null) {
                    written.keptRowId?.let(keptRowIds::add)
                } else {
                    allWritten = false
                }
            }
            // Delete obsolete and duplicate rows only after the entire update succeeded.
            obsoletePreviewRows(existing.map { it.rowId }, keptRowIds, allWritten).forEach { rowId ->
                currentCoroutineContext().ensureActive()
                runCatching {
                    resolver.delete(
                        ContentUris.withAppendedId(TvContractCompat.PreviewPrograms.CONTENT_URI, rowId),
                        null,
                        null,
                    )
                }
            }
        }
    }

    private data class ProgramWriteResult(val keptRowId: Long?)

    private fun queryExistingPrograms(channelUri: Uri): List<ExistingProgram>? = runCatching {
        resolver.query(
            channelUri,
            arrayOf(
                "_id",
                TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID,
                PROGRAM_COLUMN_POSTER_ART_URI,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(ExistingProgram(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
                }
            }
        }
    }.getOrNull()

    private suspend fun writePreviewProgram(
        channelId: Long,
        item: TvChannelContent,
        weight: Int,
        old: ExistingProgram?,
        activeArtwork: ActivePreviewArtwork,
    ): ProgramWriteResult? {
        val prepared = artworkStore.prepare(item.posterUrl, activeArtwork.protectedNames())
        currentCoroutineContext().ensureActive()
        val art = prepared ?: old?.posterUri?.takeIf(artworkStore::isUsable)
        // Keep the old cards on a transient error or when all cache space is protected.
        // A raw AVIF URL here would silently recreate the broken launcher poster.
        if (art == null && !item.posterUrl.isNullOrBlank()) return null
        val values = programValues(channelId, item, art, weight)
        val written = runCatching {
            if (old != null) {
                // TvProvider disallows changing a program’s channel after insertion.
                values.remove(TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID)
                resolver.update(
                    ContentUris.withAppendedId(TvContractCompat.PreviewPrograms.CONTENT_URI, old.rowId),
                    values,
                    null,
                    null,
                ) > 0
            } else {
                resolver.insert(TvContractCompat.PreviewPrograms.CONTENT_URI, values) != null
            }
        }.getOrDefault(false)
        if (!written) return null
        return if (old != null) {
            activeArtwork.replace(old.rowId, artworkStore.localName(art))
            ProgramWriteResult(keptRowId = old.rowId)
        } else {
            activeArtwork.addInserted(artworkStore.localName(art))
            ProgramWriteResult(keptRowId = null)
        }
    }

    private fun programValues(
        channelId: Long,
        item: TvChannelContent,
        posterUrl: String?,
        weight: Int,
    ): ContentValues = ContentValues().apply {
        put(TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID, channelId)
        put(TvContractCompat.PreviewPrograms.COLUMN_TYPE, TvContractCompat.PreviewPrograms.TYPE_TV_SERIES)
        put(PROGRAM_COLUMN_TITLE, item.title)
        put(PROGRAM_COLUMN_WEIGHT, weight)
        put(TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, item.animeId.toString())
        if (!posterUrl.isNullOrBlank()) {
            put(PROGRAM_COLUMN_POSTER_ART_URI, posterUrl)
        } else {
            putNull(PROGRAM_COLUMN_POSTER_ART_URI)
        }
        put(TvContractCompat.PreviewPrograms.COLUMN_INTENT_URI, "yummytv://details/${item.animeId}")
    }

    private data class ExistingProgram(
        val rowId: Long,
        val internalId: String?,
        val posterUri: String?,
    )

    private fun getOrCreateChannel(): Long? {
        val saved = prefs.getLong(KEY_CHANNEL_ID, -1L)
        if (saved != -1L && channelExists(saved)) return saved

        prefs.edit { remove(KEY_CHANNEL_ID) }

        val channel = Channel.Builder()
            .setType(TvContractCompat.Channels.TYPE_PREVIEW)
            .setDisplayName(context.getString(R.string.tv_preview_channel_new))
            .setAppLinkIntentUri("yummytv://home".toUri())
            .build()

        val uri = runCatching {
            resolver.insert(TvContractCompat.Channels.CONTENT_URI, channel.toContentValues())
        }.getOrNull() ?: return null

        val channelId = ContentUris.parseId(uri)
        prefs.edit { putLong(KEY_CHANNEL_ID, channelId) }
        return channelId
    }

    private fun channelExists(channelId: Long): Boolean = runCatching {
        resolver.query(
            TvContractCompat.buildChannelUri(channelId),
            arrayOf(TvContractCompat.Channels._ID),
            null,
            null,
            null,
        )?.use { it.count > 0 } ?: false
    }.getOrDefault(false)

    private fun isChannelBrowsable(channelId: Long): Boolean = runCatching {
        resolver.query(
            TvContractCompat.buildChannelUri(channelId),
            arrayOf(TvContractCompat.Channels.COLUMN_BROWSABLE),
            null,
            null,
            null,
        )?.use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) == 1
        } ?: false
    }.getOrDefault(false)
}
