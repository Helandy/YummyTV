package su.afk.yummy.tv.data.details.mapper

import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.data.details.dto.YaniAliasTitleDto
import su.afk.yummy.tv.data.details.dto.YaniAnimeDetailsDto
import su.afk.yummy.tv.data.details.dto.YaniAnimeResponseDto
import su.afk.yummy.tv.data.details.dto.YaniAnimeTranslationDto
import su.afk.yummy.tv.data.details.dto.YaniAnimeTypeDto
import su.afk.yummy.tv.data.details.dto.YaniNamedDto
import su.afk.yummy.tv.data.details.dto.YaniViewingOrderItemDto
import su.afk.yummy.tv.data.details.dto.YaniViewingOrderTranslationDto

class YaniAnimeDetailsLocalizationTest {

    private val staticDto = YaniAnimeDetailsDto(
        response = YaniAnimeResponseDto(
            animeId = 514,
            genres = listOf(YaniNamedDto(id = 14, alias = "detektiv")),
            animeStatus = YaniAliasTitleDto(alias = "released"),
            type = YaniAnimeTypeDto(value = 1, alias = "tv"),
            viewingOrder = listOf(
                YaniViewingOrderItemDto(
                    animeId = 515,
                    type = YaniAnimeTypeDto(value = 1, alias = "tv"),
                ),
            ),
            translations = mapOf(
                "ru" to YaniAnimeTranslationDto(
                    title = "Импульс мира",
                    description = "Описание RU",
                    statusTitle = "вышел",
                    typeName = "Сериал",
                    typeShortname = "ТВ",
                    genres = mapOf("14" to "Детектив"),
                    viewingOrder = mapOf(
                        "515" to
                            YaniViewingOrderTranslationDto(
                                title = "Импульс мира 2",
                                typeName = "Сериал",
                                typeShortname = "ТВ",
                            ),
                    ),
                ),
                "en" to YaniAnimeTranslationDto(
                    title = "World Trigger",
                    description = "",
                    statusTitle = "released",
                    typeName = "TV",
                    typeShortname = "TV",
                    genres = mapOf("14" to "Detective"),
                    viewingOrder = mapOf(
                        "515" to
                            YaniViewingOrderTranslationDto(
                                title = "World Trigger 2",
                                typeName = "TV",
                                typeShortname = "TV",
                            ),
                    ),
                ),
                "uk" to YaniAnimeTranslationDto(
                    title = "Імпульс світу",
                    description = "Опис UK",
                    statusTitle = "вийшов",
                    typeName = "Серіал",
                    typeShortname = "ТВ",
                    genres = mapOf("14" to "Детектив"),
                    viewingOrder = mapOf(
                        "515" to
                            YaniViewingOrderTranslationDto(
                                title = "Імпульс світу 2",
                                typeName = "Серіал",
                                typeShortname = "ТВ",
                            ),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun `applyLanguage resolves ru from translations when root is empty`() {
        val details = staticDto.applyLanguage("ru").toAnimeDetails()
        assertEquals("Импульс мира", details.title)
        assertEquals("Описание RU", details.description)
        assertEquals("вышел", details.status)
        assertEquals(listOf("Детектив"), details.genres.map { it.title })
        assertEquals(listOf("Импульс мира 2"), details.viewingOrder.map { it.title })
    }

    @Test
    fun `applyLanguage resolves en and falls back to ru for blank description`() {
        val details = staticDto.applyLanguage("en").toAnimeDetails()
        assertEquals("World Trigger", details.title)
        assertEquals("Описание RU", details.description)
        assertEquals("released", details.status)
        assertEquals(listOf("Detective"), details.genres.map { it.title })
        assertEquals(listOf("World Trigger 2"), details.viewingOrder.map { it.title })
    }

    @Test
    fun `applyLanguage normalizes ua to uk`() {
        val details = staticDto.applyLanguage("ua").toAnimeDetails()
        assertEquals("Імпульс світу", details.title)
        assertEquals("Опис UK", details.description)
        assertEquals("вийшов", details.status)
        assertEquals(listOf("Імпульс світу 2"), details.viewingOrder.map { it.title })
    }
}
