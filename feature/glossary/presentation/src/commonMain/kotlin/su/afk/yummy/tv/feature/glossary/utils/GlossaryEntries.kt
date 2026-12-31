package su.afk.yummy.tv.feature.glossary.utils

import su.afk.yummy.tv.feature.glossary.model.GlossaryCategory
import su.afk.yummy.tv.feature.glossary.model.GlossaryEntry
import su.afk.yummy.tv.feature.glossary.resources.Res
import su.afk.yummy.tv.feature.glossary.resources.glossary_arc_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_arc_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_arc_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_dub_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_dub_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_dub_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_fandub_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_fandub_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_fandub_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_fanservice_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_fanservice_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_fanservice_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_filler_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_filler_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_filler_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_hardsub_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_hardsub_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_hardsub_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_isekai_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_isekai_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_isekai_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_manga_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_manga_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_manga_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_mecha_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_mecha_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_mecha_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_ona_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_ona_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_ona_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_ongoing_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_ongoing_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_ongoing_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_opening_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_opening_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_opening_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_ova_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_ova_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_ova_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_player_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_player_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_player_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_ranobe_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_ranobe_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_ranobe_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_raw_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_raw_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_raw_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_recap_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_recap_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_recap_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_season_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_season_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_season_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_seinen_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_seinen_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_seinen_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_seiyuu_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_seiyuu_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_seiyuu_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_shoujo_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_shoujo_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_shoujo_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_shounen_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_shounen_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_shounen_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_slice_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_slice_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_slice_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_softsub_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_softsub_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_softsub_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_source_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_source_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_source_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_special_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_special_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_special_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_studio_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_studio_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_studio_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_subs_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_subs_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_subs_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_title_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_title_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_title_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_voiceover_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_voiceover_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_voiceover_term
import su.afk.yummy.tv.feature.glossary.resources.glossary_waifu_aliases
import su.afk.yummy.tv.feature.glossary.resources.glossary_waifu_definition
import su.afk.yummy.tv.feature.glossary.resources.glossary_waifu_term
/** Каталог терминов глоссария; тексты лежат в ресурсах по ключу `glossary_<key>_*`. */
val GLOSSARY_ENTRIES: List<GlossaryEntry> = listOf(
    GlossaryEntry(
        "title",
        GlossaryCategory.SLANG,
        Res.string.glossary_title_term,
        Res.string.glossary_title_aliases,
        Res.string.glossary_title_definition,
    ),
    GlossaryEntry(
        "ongoing",
        GlossaryCategory.SLANG,
        Res.string.glossary_ongoing_term,
        Res.string.glossary_ongoing_aliases,
        Res.string.glossary_ongoing_definition,
    ),
    GlossaryEntry(
        "fanservice",
        GlossaryCategory.SLANG,
        Res.string.glossary_fanservice_term,
        Res.string.glossary_fanservice_aliases,
        Res.string.glossary_fanservice_definition,
    ),
    GlossaryEntry(
        "waifu",
        GlossaryCategory.SLANG,
        Res.string.glossary_waifu_term,
        Res.string.glossary_waifu_aliases,
        Res.string.glossary_waifu_definition,
    ),
    GlossaryEntry(
        "manga",
        GlossaryCategory.GENRES,
        Res.string.glossary_manga_term,
        Res.string.glossary_manga_aliases,
        Res.string.glossary_manga_definition,
    ),
    GlossaryEntry(
        "ranobe",
        GlossaryCategory.GENRES,
        Res.string.glossary_ranobe_term,
        Res.string.glossary_ranobe_aliases,
        Res.string.glossary_ranobe_definition,
    ),
    GlossaryEntry(
        "isekai",
        GlossaryCategory.GENRES,
        Res.string.glossary_isekai_term,
        Res.string.glossary_isekai_aliases,
        Res.string.glossary_isekai_definition,
    ),
    GlossaryEntry(
        "shounen",
        GlossaryCategory.GENRES,
        Res.string.glossary_shounen_term,
        Res.string.glossary_shounen_aliases,
        Res.string.glossary_shounen_definition,
    ),
    GlossaryEntry(
        "shoujo",
        GlossaryCategory.GENRES,
        Res.string.glossary_shoujo_term,
        Res.string.glossary_shoujo_aliases,
        Res.string.glossary_shoujo_definition,
    ),
    GlossaryEntry(
        "seinen",
        GlossaryCategory.GENRES,
        Res.string.glossary_seinen_term,
        Res.string.glossary_seinen_aliases,
        Res.string.glossary_seinen_definition,
    ),
    GlossaryEntry(
        "mecha",
        GlossaryCategory.GENRES,
        Res.string.glossary_mecha_term,
        Res.string.glossary_mecha_aliases,
        Res.string.glossary_mecha_definition,
    ),
    GlossaryEntry(
        "slice",
        GlossaryCategory.GENRES,
        Res.string.glossary_slice_term,
        Res.string.glossary_slice_aliases,
        Res.string.glossary_slice_definition,
    ),
    GlossaryEntry(
        "ova",
        GlossaryCategory.GENRES,
        Res.string.glossary_ova_term,
        Res.string.glossary_ova_aliases,
        Res.string.glossary_ova_definition,
    ),
    GlossaryEntry(
        "ona",
        GlossaryCategory.GENRES,
        Res.string.glossary_ona_term,
        Res.string.glossary_ona_aliases,
        Res.string.glossary_ona_definition,
    ),
    GlossaryEntry(
        "special",
        GlossaryCategory.GENRES,
        Res.string.glossary_special_term,
        Res.string.glossary_special_aliases,
        Res.string.glossary_special_definition,
    ),
    GlossaryEntry(
        "source",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_source_term,
        Res.string.glossary_source_aliases,
        Res.string.glossary_source_definition,
    ),
    GlossaryEntry(
        "season",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_season_term,
        Res.string.glossary_season_aliases,
        Res.string.glossary_season_definition,
    ),
    GlossaryEntry(
        "arc",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_arc_term,
        Res.string.glossary_arc_aliases,
        Res.string.glossary_arc_definition,
    ),
    GlossaryEntry(
        "filler",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_filler_term,
        Res.string.glossary_filler_aliases,
        Res.string.glossary_filler_definition,
    ),
    GlossaryEntry(
        "recap",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_recap_term,
        Res.string.glossary_recap_aliases,
        Res.string.glossary_recap_definition,
    ),
    GlossaryEntry(
        "opening",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_opening_term,
        Res.string.glossary_opening_aliases,
        Res.string.glossary_opening_definition,
    ),
    GlossaryEntry(
        "studio",
        GlossaryCategory.PRODUCTION,
        Res.string.glossary_studio_term,
        Res.string.glossary_studio_aliases,
        Res.string.glossary_studio_definition,
    ),
    GlossaryEntry(
        "dub",
        GlossaryCategory.VOICE,
        Res.string.glossary_dub_term,
        Res.string.glossary_dub_aliases,
        Res.string.glossary_dub_definition,
    ),
    GlossaryEntry(
        "voiceover",
        GlossaryCategory.VOICE,
        Res.string.glossary_voiceover_term,
        Res.string.glossary_voiceover_aliases,
        Res.string.glossary_voiceover_definition,
    ),
    GlossaryEntry(
        "fandub",
        GlossaryCategory.VOICE,
        Res.string.glossary_fandub_term,
        Res.string.glossary_fandub_aliases,
        Res.string.glossary_fandub_definition,
    ),
    GlossaryEntry(
        "seiyuu",
        GlossaryCategory.VOICE,
        Res.string.glossary_seiyuu_term,
        Res.string.glossary_seiyuu_aliases,
        Res.string.glossary_seiyuu_definition,
    ),
    GlossaryEntry(
        "subs",
        GlossaryCategory.VOICE,
        Res.string.glossary_subs_term,
        Res.string.glossary_subs_aliases,
        Res.string.glossary_subs_definition,
    ),
    GlossaryEntry(
        "hardsub",
        GlossaryCategory.VOICE,
        Res.string.glossary_hardsub_term,
        Res.string.glossary_hardsub_aliases,
        Res.string.glossary_hardsub_definition,
    ),
    GlossaryEntry(
        "softsub",
        GlossaryCategory.VOICE,
        Res.string.glossary_softsub_term,
        Res.string.glossary_softsub_aliases,
        Res.string.glossary_softsub_definition,
    ),
    GlossaryEntry(
        "raw",
        GlossaryCategory.VOICE,
        Res.string.glossary_raw_term,
        Res.string.glossary_raw_aliases,
        Res.string.glossary_raw_definition,
    ),
    GlossaryEntry(
        "player",
        GlossaryCategory.VOICE,
        Res.string.glossary_player_term,
        Res.string.glossary_player_aliases,
        Res.string.glossary_player_definition,
    ),
)
