package su.afk.yummy.tv.core.tv

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.tvprovider.media.tv.Channel
import androidx.tvprovider.media.tv.TvContractCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.core.tv.api.TvChannelContent
import su.afk.yummy.tv.core.tv.artwork.TvArtworkStore
import javax.inject.Inject
import javax.inject.Singleton

private const val PREFS_NAME = "tv_provider_prefs"
private const val KEY_CHANNEL_ID = "preview_channel_id"

// TvContractCompat.ProgramColumns constants are @RestrictTo — use raw column names instead.
private const val PROGRAM_COLUMN_TITLE = "title"
private const val PROGRAM_COLUMN_POSTER_ART_URI = "poster_art_uri"
private const val PROGRAM_COLUMN_WEIGHT = "weight"

private const val MAX_PROGRAMS = 20

@Singleton
class PreviewChannelManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val artworkStore: TvArtworkStore,
) {
    private val resolver = context.contentResolver
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _browsableRequest = MutableSharedFlow<Long>(replay = 1)
    val browsableRequest: SharedFlow<Long> = _browsableRequest

    private val _isBrowsable = MutableStateFlow(false)
    val isBrowsable: StateFlow<Boolean> = _isBrowsable

    fun checkBrowsable() {
        val channelId = prefs.getLong(KEY_CHANNEL_ID, -1L)
        _isBrowsable.value = channelId != -1L && isChannelBrowsable(channelId)
    }

    fun requestBrowsable() {
        val channelId = getOrCreateChannel() ?: return
        _browsableRequest.tryEmit(channelId)
    }

    /** Runs in the IO application scope; serialize refreshes so active artwork cannot be evicted. */
    @Synchronized
    fun syncNewContent(items: List<TvChannelContent>) {
        if (items.isEmpty()) return
        val channelId = getOrCreateChannel() ?: return
        val channelUri = TvContractCompat.buildPreviewProgramsUriForChannel(channelId)
        // If reading fails, leave existing cards and their images intact.
        val existing = runCatching {
            resolver.query(
                channelUri,
                arrayOf("_id", TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, PROGRAM_COLUMN_POSTER_ART_URI),
                null, null, null,
            )?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(ExistingProgram(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
                    }
                }
            }
        }.getOrNull() ?: return
        val protected = existing.mapNotNull { artworkStore.localName(it.posterUri) }.toMutableSet()
        val wanted = items.distinctBy { it.animeId }.take(MAX_PROGRAMS)
        val previousById = existing.associateBy { it.internalId }
        var allWritten = true
        wanted.forEachIndexed { index, item ->
            val old = previousById[item.animeId.toString()]
            val art = artworkStore.prepare(item.posterUrl, protected)
                ?: old?.posterUri?.takeIf(artworkStore::isUsable) ?: item.posterUrl
            artworkStore.localName(art)?.let(protected::add)
            val values = programValues(channelId, item, art, MAX_PROGRAMS - index)
            val written = runCatching {
                if (old != null) {
                    // TvProvider disallows changing a program’s channel after insertion.
                    values.remove(TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID)
                    resolver.update(ContentUris.withAppendedId(TvContractCompat.PreviewPrograms.CONTENT_URI, old.rowId), values, null, null) > 0
                } else {
                    resolver.insert(TvContractCompat.PreviewPrograms.CONTENT_URI, values) != null
                }
            }.getOrDefault(false)
            if (!written) allWritten = false
        }
        // Never clear the entire channel first: on a partial failure its existing cards remain.
        if (allWritten) {
            val wantedIds = wanted.map { it.animeId.toString() }.toSet()
            existing.filterNot { it.internalId in wantedIds }.forEach { old ->
                runCatching {
                    resolver.delete(ContentUris.withAppendedId(TvContractCompat.PreviewPrograms.CONTENT_URI, old.rowId), null, null)
                }
            }
        }
    }

    private fun programValues(channelId: Long, item: TvChannelContent, posterUrl: String?, weight: Int): ContentValues =
        ContentValues().apply {
            put(TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID, channelId)
            put(TvContractCompat.PreviewPrograms.COLUMN_TYPE, TvContractCompat.PreviewPrograms.TYPE_TV_SERIES)
            put(PROGRAM_COLUMN_TITLE, item.title)
            put(PROGRAM_COLUMN_WEIGHT, weight)
            put(TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, item.animeId.toString())
            if (!posterUrl.isNullOrBlank()) put(PROGRAM_COLUMN_POSTER_ART_URI, posterUrl)
            put(TvContractCompat.PreviewPrograms.COLUMN_INTENT_URI, "yummytv://details/${item.animeId}")
        }

    private data class ExistingProgram(val rowId: Long, val internalId: String?, val posterUri: String?)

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

    private fun channelExists(channelId: Long): Boolean =
        runCatching {
            resolver.query(
                TvContractCompat.buildChannelUri(channelId),
                arrayOf(TvContractCompat.Channels._ID),
                null, null, null,
            )?.use { it.count > 0 } ?: false
        }.getOrDefault(false)

    private fun isChannelBrowsable(channelId: Long): Boolean =
        runCatching {
            resolver.query(
                TvContractCompat.buildChannelUri(channelId),
                arrayOf(TvContractCompat.Channels.COLUMN_BROWSABLE),
                null, null, null,
            )?.use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) == 1
            } ?: false
        }.getOrDefault(false)
}
