package su.afk.yummy.tv.domain.anime.utils

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeVideoSkipSegment
import su.afk.yummy.tv.core.model.anime.AnimeVideoSkips
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DubbingMatchUtilsTest {

    private val yummy = listOf(
        "Озвучка AniLibria",
        "Озвучка AniDUB Online",
        "Озвучка SHIZA Project",
        "Озвучка Dream Cast",
        "Озвучка Дубляж ОРТ",
        "Субтитры Wakanim",
    )

    @Test
    fun `domain suffix and case are ignored`() {
        assertEquals("Озвучка AniLibria", matchDubbingName("anilibria.tv", yummy))
        assertEquals("Озвучка AniLibria", matchDubbingName("AniLibria", yummy))
    }

    @Test
    fun `exact full name wins when voice and dubbing share a studio`() {
        val both = listOf("Озвучка AniLibria", "Дубляж AniLibria")
        assertEquals("Дубляж AniLibria", matchDubbingName("Дубляж AniLibria", both))
        assertEquals("Озвучка AniLibria", matchDubbingName("Озвучка AniLibria", both))
    }

    @Test
    fun `noise words and spacing are ignored`() {
        assertEquals("Озвучка AniDUB Online", matchDubbingName("Anidub", yummy))
        assertEquals("Озвучка SHIZA Project", matchDubbingName("Shiza", yummy))
        assertEquals("Озвучка Dream Cast", matchDubbingName("DreamCast", yummy))
    }

    @Test
    fun `studio balancers attach to their yani voiceovers`() {
        val pool = listOf("Озвучка Animedia", "Озвучка AniStar", "Субтитры Wakanim")
        assertEquals("Озвучка Animedia", matchDubbingName("Amedia", pool))
        assertEquals("Озвучка AniStar", matchDubbingName("AniStar", pool))
        assertEquals("Озвучка AniStar", matchDubbingName("Анистар", pool))
        assertEquals("Озвучка Animedia", matchDubbingName("Анимедиа", pool))
        assertNull(matchDubbingName("Amedia", listOf("Озвучка AniLibria")))
    }

    @Test
    fun `jam club balancer attaches to yani jam`() {
        val pool = listOf("Озвучка JAM", "Озвучка AniStar")
        assertEquals("Озвучка JAM", matchDubbingName("JAM CLUB", pool))
        assertEquals("Озвучка JAM", matchDubbingName("Озвучка JAM CLUB", pool))
    }

    @Test
    fun `studio twins all get the balancer`() {
        val pool = listOf("Озвучка AniMedia", "Озвучка Animedia", "Озвучка AniStar")
        assertEquals(listOf("Озвучка AniMedia", "Озвучка Animedia"), matchDubbingNames("Amedia", pool))
        val base = listOf(
            video(1, "Озвучка AniMedia", "Плеер Kodik", "https://k/1"),
            video(2, "Озвучка Animedia", "Плеер Kodik", "https://k/2"),
        )
        val merged = mergeExtraDubbings(base, listOf(video(-5, "Amedia", "Amedia", "source://amedia/1")))
        assertEquals(listOf("Озвучка AniMedia", "Озвучка Animedia"), merged.map { it.dubbing })
        assertEquals(-5, merged[0].id)
        assert(merged[1].id != merged[0].id && merged[1].id < 0)
        assertEquals("source://amedia/1", merged[1].iframeUrl)
    }

    @Test
    fun `voice and dubbing of one studio both get the balancer`() {
        val pool = listOf("Озвучка AniLibria", "Дубляж AniLibria", "Субтитры AniLibria")
        assertEquals(listOf("Озвучка AniLibria", "Дубляж AniLibria"), matchDubbingNames("anilibria", pool))
        // Точное имя по-прежнему выбирает ровно одну.
        assertEquals(listOf("Дубляж AniLibria"), matchDubbingNames("Дубляж AniLibria", pool))
    }

    @Test
    fun `4k team names find their yani dubbings`() {
        assertEquals(
            listOf("Озвучка AniLibria"),
            matchDubbingNames("AniLiberty (AniLibria)", listOf("Озвучка AniLibria", "Озвучка AniStar")),
        )
        assertEquals(listOf("Озвучка AniLibria"), matchDubbingNames("AniLiberty", listOf("Озвучка AniLibria")))
        assertEquals(
            listOf("Озвучка Freedub", "Дубляж Freedub"),
            matchDubbingNames("FreedubStudio", listOf("Озвучка Freedub", "Дубляж Freedub", "Озвучка AniDUB")),
        )
    }

    @Test
    fun `different studios sharing a loose key are still not merged`() {
        val pool = listOf("Озвучка AniDUB", "Озвучка AniDUB Online")
        assertNull(matchDubbingName("Anidub Studio", pool))
    }

    @Test
    fun `ambiguous loose match is not merged`() {
        val pool = listOf("Озвучка AniDUB", "Озвучка AniDUB Online")
        assertEquals("Озвучка AniDUB", matchDubbingName("AniDUB", pool))
        assertNull(matchDubbingName("Anidub Studio", pool))
    }

    @Test
    fun `subtitles and voice are not mixed`() {
        assertEquals("Субтитры Wakanim", matchDubbingName("Субтитры Wakanim", yummy))
    }

    @Test
    fun `composite names match as sets`() {
        val pool = listOf("Озвучка AniLibria & Shiza")
        assertEquals("Озвучка AniLibria & Shiza", matchDubbingName("Shiza / AniLibria", pool))
    }

    @Test
    fun `studio band russian and latin spellings match`() {
        assertEquals(
            "Озвучка Студийная банда",
            matchDubbingName("StudioBand", listOf("Озвучка Студийная банда", "Озвучка AniLibria")),
        )
        assertEquals(
            "Озвучка StudioBand",
            matchDubbingName("Студийная банда", listOf("Озвучка StudioBand", "Озвучка AniLibria")),
        )
    }

    @Test
    fun `merge keeps source url and renames matched dubbing`() {
        val base = listOf(video(1, "Озвучка AniLibria", "AniLibria", "https://kodik"))
        val extras = listOf(
            video(-1, "anilibria.tv", "4K", "source://anime4k/1/1/1/anilibria.tv"),
            video(-2, "Unknown Team", "4K", "source://anime4k/1/1/1/Unknown"),
        )
        val merged = mergeExtraDubbings(base, extras)
        assertEquals("Озвучка AniLibria", merged[0].dubbing)
        assertEquals("source://anime4k/1/1/1/anilibria.tv", merged[0].iframeUrl)
        assertEquals("Unknown Team", merged[1].dubbing)
    }

    @Test
    fun `real 4k names from the live api`() {
        val pool = listOf(
            "Озвучка Animedia", "Озвучка AniMedia", "Озвучка StudioBand", "Озвучка Дубляж StudioBand",
            "Озвучка КОМНАТА ДИДИ (Альтернативная)", "Озвучка Комната Диди", "Озвучка Дублированная",
            "Озвучка ТО Дубляжная", "Озвучка Дубляж ТО Дубляжная", "Озвучка Дубляж Мосфильм-Мастер",
            "Озвучка Мосфильм", "Субтитры Crunchyroll", "Озвучка Crunchyroll", "Субтитры Netflix",
        )
        assertEquals("Озвучка Animedia", matchDubbingName("Animedia", pool))
        assertEquals("Озвучка StudioBand", matchDubbingName("Studio Band", pool))
        assertEquals("Озвучка Комната Диди", matchDubbingName("КОМНАТА ДИДИ", pool))
        assertEquals("Озвучка КОМНАТА ДИДИ (Альтернативная)", matchDubbingName("КОМНАТА ДИДИ альтернативная", pool))
        assertEquals("Озвучка Дублированная", matchDubbingName("Дублированный", pool))
        assertEquals("Озвучка ТО Дубляжная", matchDubbingName("Дубляжная", pool))
        assertEquals("Озвучка Дубляж Мосфильм-Мастер", matchDubbingName("Мосфильм-Мастер", pool))
        assertEquals("Субтитры Crunchyroll", matchDubbingName("Crunchyroll.Subtitles", pool))
        assertEquals("Субтитры Netflix", matchDubbingName("Netflix.Subtitles", pool))
        assertEquals("Озвучка Freedub", matchDubbingName("FreedubStudio", pool + "Озвучка Freedub"))
        assertEquals(
            "Субтитры Kazoku Project",
            matchDubbingName(
                "Kazoku Project|Субтитры",
                pool + "Субтитры Kazoku Project" + "Озвучка Kazoku Project",
            ),
        )
        assertEquals("Субтитры", matchDubbingName("Субтитры в 4К", pool + "Субтитры"))
        assertEquals("Субтитры Wakanim", matchDubbingName("Wakanim", pool + "Субтитры Wakanim"))
        assertNull(matchDubbingName("AniLibria.Subtitles", pool + "Озвучка AniLibria"))
        assertNull(matchDubbingName("Дубляж ORD Studio [4K]", pool))
        assertNull(matchDubbingName("USB Voice", pool))
    }

    @Test
    fun `extra video takes skips of the same dubbing and episode`() {
        val opening = AnimeVideoSkipSegment(startMs = 60_000L, endMs = 150_000L)
        val skips = AnimeVideoSkips(opening = opening)
        val base = listOf(
            video(1, "Озвучка AniLibria", "Kodik", "k1").copy(episode = "01"),
            video(2, "Озвучка AniLibria", "CVH", "c1").copy(episode = "01", skips = skips),
            video(3, "Озвучка AniLibria", "CVH", "c2").copy(episode = "02"),
        )
        val extras = listOf(
            video(-1, "AniLibria", "4K", "e1").copy(episode = "1"),
            video(-2, "AniLibria", "4K", "e2").copy(episode = "2"),
            video(-3, "Unknown Team", "4K", "e3").copy(episode = "1"),
        )
        val merged = mergeExtraDubbings(base, extras)
        assertEquals(skips, merged[0].skips)
        assertEquals(AnimeVideoSkips(), merged[1].skips)
        assertEquals(AnimeVideoSkips(), merged[2].skips)
    }

    @Test
    fun `extra video keeps its own skips`() {
        val own = AnimeVideoSkips(opening = AnimeVideoSkipSegment(startMs = 1_000L, endMs = 2_000L))
        val other = AnimeVideoSkips(opening = AnimeVideoSkipSegment(startMs = 60_000L, endMs = 150_000L))
        val base = listOf(video(1, "Озвучка AniLibria", "Kodik", "k1").copy(skips = other))
        val extras = listOf(video(-1, "AniLibria", "4K", "e1").copy(skips = own))
        assertEquals(own, mergeExtraDubbings(base, extras)[0].skips)
    }

    @Test
    fun `retain base dubbings drops unmatched extras`() {
        val base = listOf(video(1, "Озвучка AniLibria", "Kodik", "https://kodik"))
        val extras = listOf(
            video(-1, "AniLibria", "AniLibria", "source://anilibria/1/1"),
            video(-2, "Unknown Team", "AniLibria", "source://anilibria/1/2"),
        )
        val kept = retainBaseDubbings(base, mergeExtraDubbings(base, extras))
        assertEquals(listOf("source://anilibria/1/1"), kept.map { it.iframeUrl })
        assertEquals("Озвучка AniLibria", kept[0].dubbing)
    }

    @Test
    fun `retain base dubbings drops everything when base is empty`() {
        val extras = listOf(video(-1, "AniLibria", "AniLibria", "source://anilibria/1/1"))
        assertEquals(emptyList<AnimeVideo>(), retainBaseDubbings(emptyList(), mergeExtraDubbings(emptyList(), extras)))
    }

    @Test
    fun `lower priority duplicate of dubbing player and episode is dropped, other episodes and players stay`() {
        val mikai = listOf(
            video(-1, "QTV", "Moon", "source://mikai/moon/a", episode = "1"),
            video(-2, "QTV", "Ashdi", "source://mikai/ashdi/1", episode = "1"),
        )
        val animeOn = listOf(
            video(-3, "qtv", "Moon", "source://animeon/1/1/1/1", episode = "1"),
            video(-4, "QTV", "Moon", "source://animeon/1/2/1/1", episode = "2"),
            video(-5, "QTV", "Fenix", "source://animeon/1/1/1/2", episode = "1"),
            video(-6, "Другая", "Moon", "source://animeon/2/1/1/1", episode = "1"),
        )

        assertEquals(listOf(-1, -2, -4, -5, -6), dropDuplicateExtras(listOf(mikai, animeOn)).map { it.id })
    }

    @Test
    fun `duplicates inside one source and a single source are kept, episode spelling is ignored`() {
        val one = listOf(
            video(-1, "QTV", "Moon", "source://a/1", episode = "01"),
            video(-2, "QTV", "Moon", "source://a/2", episode = "01"),
        )
        assertEquals(listOf(-1, -2), dropDuplicateExtras(listOf(one)).map { it.id })
        assertEquals(
            listOf(-1, -2),
            dropDuplicateExtras(listOf(one, listOf(video(-3, "QTV", "Moon", "source://b/1", episode = "1")))).map {
                it.id
            },
        )
    }

    @Test
    fun `drop duplicates in base gives Yani CVH priority over extra CVH`() {
        val base = listOf(
            video(1, "Озвучка AniLibria", "Плеер CVH", "//ru.yummyani.me/iframeCVH.html?1", episode = "1"),
            video(2, "Озвучка AniLibria", "Плеер Kodik", "//kodik.info/1", episode = "2"),
        )
        val extras = listOf(
            video(-1, "Многоголосый AniLibria", "CVH", "source://cvh/?anime_id=1&episode=1", episode = "1"),
            video(-2, "Многоголосый AniLibria", "CVH", "source://cvh/?anime_id=1&episode=2", episode = "2"),
            video(-3, "Дубляж Студийная Банда", "CVH", "source://cvh/?anime_id=1&episode=1", episode = "1"),
        )
        val merged = mergeExtraDubbings(base, extras)
        val kept = dropDuplicatesInBase(base, merged)
        assertEquals(listOf(-2, -3), kept.map { it.id })
    }

    private fun video(
        id: Int,
        dubbing: String,
        player: String,
        url: String,
        episode: String = "1",
    ) = AnimeVideo(
        id = id,
        episode = episode,
        dubbing = dubbing,
        player = player,
        playerId = null,
        iframeUrl = url,
        durationSeconds = null,
    )
}
