package su.afk.yummy.tv.core.storage.di

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.storage.mapper.toAnimeWatchProgress
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressEntry
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopStorageModuleTest {
    @Test
    fun progressSurvivesReopeningAndStaysScopedToOwner() = runBlocking {
        val dir = Files.createTempDirectory("yummy-room").toFile()
        val file = dir.resolve("cache.db")
        val entry = WatchProgressEntry(
            animeId = 12, episode = "1", videoId = 32, episodeUrl = "episode",
            positionMs = 321, durationMs = 800, updatedAt = 1234, animeTitle = "title",
            posterUrl = "poster", playerName = "player", dubbing = "dub", screenshotUrl = "shot", ownerId = 42,
        )
        try {
            createFirstDesktopSchema(file)
            val first = DesktopStorageModule.createAppDatabase(file)
            try {
                assertEquals(entry, first.watchProgressDao().get(12, "1", ownerId = 42))
                first.watchProgressDao().save(entry.copy(positionMs = 400))
            } finally {
                first.close()
            }
            val second = DesktopStorageModule.createAppDatabase(file)
            try {
                val dao = second.watchProgressDao()
                assertNull(dao.get(12, "1", ownerId = 0))
                val actual = dao.get(12, "1", ownerId = 42)
                assertEquals(entry.copy(positionMs = 400), actual)
                assertEquals(
                    AnimeWatchProgress(
                        12, "1", 32, "episode", 400, 800, 1234,
                        "title", "poster", "player", "dub", "shot",
                    ),
                    actual?.toAnimeWatchProgress(),
                )
            } finally {
                second.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    /** Открываем именно первую схему Desktop, даже когда текущая версия Room увеличится. */
    private fun createFirstDesktopSchema(file: File) {
        val resource = "/su.afk.yummy.tv.core.storage.db.AppDatabase/72.json"
        val schema = checkNotNull(javaClass.getResourceAsStream(resource)).bufferedReader().use { it.readText() }
        val database = Json.parseToJsonElement(schema).jsonObject.getValue("database").jsonObject
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        try {
            for (entity in database.getValue("entities").jsonArray) {
                val table = entity.jsonObject
                val name = table.getValue("tableName").jsonPrimitive.content
                for (statement in listOf(entity) + table["indices"]?.jsonArray.orEmpty()) {
                    val sql = statement.jsonObject.getValue("createSql").jsonPrimitive.content
                    connection.execSQL(sql.replace("\${TABLE_NAME}", name))
                }
            }
            database.getValue("setupQueries").jsonArray.forEach { connection.execSQL(it.jsonPrimitive.content) }
            connection.execSQL("PRAGMA user_version = 72")
            connection.execSQL(
                """
                INSERT INTO watch_progress (animeId, episode, videoId, episodeUrl, positionMs, durationMs,
                    updatedAt, animeTitle, posterUrl, playerName, dubbing, screenshotUrl, ownerId)
                VALUES (12, '1', 32, 'episode', 321, 800, 1234, 'title', 'poster', 'player', 'dub', 'shot', 42)
                """.trimIndent(),
            )
        } finally {
            connection.close()
        }
    }
}
