package su.afk.yummy.tv.core.storage.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP INDEX IF EXISTS index_video_downloads_duplicate_key")
        db.execSQL(
            """
            DELETE FROM video_downloads
            WHERE id NOT IN (
                SELECT kept.id
                FROM video_downloads AS kept
                WHERE kept.id = (
                    SELECT candidate.id
                    FROM video_downloads AS candidate
                    WHERE candidate.animeId = kept.animeId
                      AND candidate.episode = kept.episode
                    ORDER BY candidate.updatedAt DESC, candidate.id DESC
                    LIMIT 1
                )
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_video_downloads_duplicate_key
            ON video_downloads(animeId, episode)
            """.trimIndent(),
        )
    }
}

internal val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE search_items ADD COLUMN year INTEGER")
    }
}

internal val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_top_items ADD COLUMN year INTEGER")
    }
}

internal val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN year INTEGER")
    }
}

internal val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE home_feed_items ADD COLUMN year INTEGER")
    }
}

internal val MIGRATION_36_37 = object : Migration(36, 37) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS remote_continue_watching")
    }
}

internal val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE collection_details " +
                "ADD COLUMN ownerId INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE collection_details " +
                "ADD COLUMN isPublic INTEGER NOT NULL DEFAULT 0",
        )
    }
}

/**
 * Normalizes databases created by an intermediate version 38 build.
 * Their schema already matches version 39, but Room must validate it and store the current hash.
 */
internal val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) = Unit
}

internal val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_detail_named_items ADD COLUMN itemUrl TEXT")
        // Старый кэш не содержит URL студий. Инвалидируем только детали аниме,
        // чтобы первый показ заново получил кликабельные метаданные из API.
        db.execSQL("DELETE FROM anime_details")
    }
}

internal val MIGRATION_40_41 = object : Migration(40, 41) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_details ADD COLUMN reviewsCount INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS document_cache (" +
                "cacheKey TEXT NOT NULL, payload TEXT NOT NULL, cachedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(cacheKey))",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_document_cache_cachedAt " +
                "ON document_cache(cachedAt)",
        )
    }
}

/**
 * Normalizes databases created before reviewsCount declared its Room default value.
 * The physical schema is unchanged; completing the migration stores the current identity hash.
 */
internal val MIGRATION_41_42 = object : Migration(41, 42) {
    override fun migrate(db: SupportSQLiteDatabase) = Unit
}

internal val MIGRATION_42_43 = object : Migration(42, 43) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN exportStatus TEXT NOT NULL DEFAULT 'Idle'")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN exportProgress REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN exportDirectoryUri TEXT")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN exportedFileUri TEXT")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN exportErrorMessage TEXT")
    }
}

internal val MIGRATION_43_44 = object : Migration(43, 44) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_details ADD COLUMN malId INTEGER")
    }
}

internal val MIGRATION_44_45 = object : Migration(44, 45) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS alloha_track_preference (" +
                "animeId INTEGER NOT NULL, dubbing TEXT NOT NULL, player TEXT NOT NULL, " +
                "audioLabel TEXT, subtitleLanguage TEXT, subtitleLabel TEXT, " +
                "subtitleOff INTEGER NOT NULL DEFAULT 0, updatedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(animeId, dubbing, player))",
        )
    }
}

internal val MIGRATION_45_46 = object : Migration(45, 46) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS video_subscription_selection (" +
                "userId INTEGER NOT NULL, animeId INTEGER NOT NULL, " +
                "playerKey TEXT NOT NULL, dubbingKey TEXT NOT NULL, " +
                "videoId INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(userId, animeId, playerKey, dubbingKey))",
        )
    }
}

internal val MIGRATION_46_47 = object : Migration(46, 47) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_videos ADD COLUMN subscribed INTEGER NOT NULL DEFAULT 0")
        // Состояние подписки отдаёт сам сервер в /anime/{id}/videos — локальная таблица не нужна.
        db.execSQL("DROP TABLE IF EXISTS video_subscription_selection")
        // Флаг subscribed появляется только в авторизованном ответе: помечаем кэш видео устаревшим,
        // чтобы первый показ перечитал его с сервера.
        db.execSQL("UPDATE anime_video_caches SET cachedAt = 0")
    }
}

/**
 * Схема ключей кэша для загрузок. Существующие строки остаются в схеме 0 (legacy): их HLS/DASH
 * сегменты лежат под сырыми URL и по ним неотличимы от чужих, поэтому такие загрузки продолжают
 * читаться и удаляться по-старому, а новые пишутся уже в неймспейс своего cacheKey.
 */
internal val MIGRATION_47_48 = object : Migration(47, 48) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN cacheKeyScheme INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Год выхода тайтла в библиотеке. Приходит вместе со списками пользователя и из деталей, поэтому
 * старые записи заполняются сами при ближайшей синхронизации — разовый бэкфилл не нужен.
 */
internal val MIGRATION_48_49 = object : Migration(48, 49) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE library ADD COLUMN year INTEGER")
    }
}

/**
 * Дата выхода следующей серии. Приходит вместе со списками пользователя, поэтому старые записи
 * заполняются сами при ближайшей синхронизации — разовый бэкфилл не нужен.
 */
internal val MIGRATION_49_50 = object : Migration(49, 50) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE account_user_list_items ADD COLUMN nextEpisodeAtSeconds INTEGER",
        )
        db.execSQL("ALTER TABLE library ADD COLUMN nextEpisodeAtSeconds INTEGER")
    }
}

/**
 * Общий рейтинг тайтла в библиотеке — нужен для сортировки списков. Приходит вместе со списками
 * пользователя, поэтому старые записи заполняются сами при ближайшей синхронизации.
 */
internal val MIGRATION_50_51 = object : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE library ADD COLUMN rating REAL")
    }
}

/**
 * Сезон выхода тайтла (квартал года). Приходит вместе со списками пользователя, поэтому старые
 * записи заполняются сами при ближайшей синхронизации — разовый бэкфилл не нужен.
 */
internal val MIGRATION_51_52 = object : Migration(51, 52) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE account_user_list_items ADD COLUMN season TEXT")
        db.execSQL("ALTER TABLE library ADD COLUMN season TEXT")
    }
}

/**
 * Локальный список отложенных серий. Серверного аналога нет, список начинается пустым —
 * бэкфилл не нужен.
 */
internal val MIGRATION_52_53 = object : Migration(52, 53) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS watch_later (
                animeId INTEGER NOT NULL,
                episode TEXT NOT NULL,
                animeTitle TEXT NOT NULL,
                posterUrl TEXT NOT NULL,
                screenshotUrl TEXT NOT NULL,
                addedAt INTEGER NOT NULL,
                PRIMARY KEY(animeId, episode)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_watch_later_addedAt ON watch_later (addedAt)")
    }
}

internal val MIGRATION_53_54 = object : Migration(53, 54) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pending_mutations (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                type TEXT NOT NULL,
                payloadJson TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                attemptCount INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

/**
 * Ссылки на аниме из текста уведомлений. Кэш ленты короткоживущий и перезаполняется при
 * ближайшей загрузке, поэтому для старых строк достаточно пустого списка.
 */
internal val MIGRATION_54_55 = object : Migration(54, 55) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE account_notifications ADD COLUMN linksJson TEXT NOT NULL DEFAULT '[]'")
    }
}

/**
 * Кэш вкладки «Топ» больше не нужен: топ теперь часть каталога и идёт через общий кэш поиска.
 * Индексы таблиц удаляются вместе с ними.
 */
internal val MIGRATION_55_56 = object : Migration(55, 56) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS anime_top_items")
        db.execSQL("DROP TABLE IF EXISTS anime_top_pages")
    }
}

/**
 * Тайтл комментария для ленты комментариев пользователя (`item_data` в ответе API).
 * Старые строки кэша остаются без тайтла и перезаписываются при ближайшей загрузке.
 */
internal val MIGRATION_56_57 = object : Migration(56, 57) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE comment_items ADD COLUMN itemObjectId INTEGER")
        db.execSQL("ALTER TABLE comment_items ADD COLUMN itemTitle TEXT")
        db.execSQL("ALTER TABLE comment_items ADD COLUMN itemPosterUrl TEXT")
    }
}

/**
 * Тип тайтла (короткое имя с сервера: «ТВ», «OVA»…) и статус выхода для карточек библиотеки и
 * списков профиля. Старые строки остаются пустыми и дозаполняются при ближайшей синхронизации.
 */
internal val MIGRATION_57_58 = object : Migration(57, 58) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE library ADD COLUMN kind TEXT")
        db.execSQL("ALTER TABLE library ADD COLUMN releaseStatus TEXT")
        db.execSQL("ALTER TABLE account_user_list_items ADD COLUMN kind TEXT")
        db.execSQL("ALTER TABLE account_user_list_items ADD COLUMN releaseStatus TEXT")
    }
}

/**
 * Время последнего визита в кэше профиля и пол в кэше друзей — для статуса «в сети».
 * Старые строки остаются с нулями и перезаписываются при ближайшей загрузке.
 */
internal val MIGRATION_58_59 = object : Migration(58, 59) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE account_user_profile_summary_caches ADD COLUMN lastOnlineSeconds INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL("ALTER TABLE account_user_friends ADD COLUMN sex INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Счётчики тайтла (комментарии, посты, списки, трейлеры, видео блогеров) приходят в самом ответе
 * `/anime/{id}`. Кэш деталей сбрасывается, чтобы они заполнились при ближайшей загрузке.
 */
internal val MIGRATION_59_60 = object : Migration(59, 60) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (column in listOf(
            "commentsCount",
            "parentCommentsCount",
            "postsCount",
            "listsCount",
            "trailersCount",
            "bloggerVideosCount",
        )) {
            db.execSQL("ALTER TABLE anime_details ADD COLUMN $column INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("DELETE FROM anime_details")
    }
}

/**
 * Каталог коллекций: в карточке TV три постера вместо одного. Страницы каталога — короткий кэш,
 * поэтому сбрасываем их, чтобы они заново заполнились с полным набором постеров.
 */
internal val MIGRATION_60_61 = object : Migration(60, 61) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE collection_catalog_items ADD COLUMN posterUrls TEXT NOT NULL DEFAULT ''")
        db.execSQL("DELETE FROM collection_catalog_items")
        db.execSQL("DELETE FROM collection_catalog_pages")
    }
}

/**
 * Коллекции аккаунта (в т.ч. «коллекции тайтла»): в карточке три постера вместо одного.
 * Страницы — короткий кэш, сбрасываем их, чтобы они заполнились заново.
 */
internal val MIGRATION_61_62 = object : Migration(61, 62) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE account_collection_items ADD COLUMN posterUrls TEXT NOT NULL DEFAULT ''")
        db.execSQL("DELETE FROM account_collection_items")
        db.execSQL("DELETE FROM account_collection_pages")
    }
}

/**
 * Коллекции аккаунта: добавляем число лайков. Колонка могла уже появиться в dev-сборке схемы 62,
 * поэтому добавляем её только при отсутствии.
 */
internal val MIGRATION_62_63 = object : Migration(62, 63) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val hasLikes = db.query("PRAGMA table_info(account_collection_items)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            generateSequence { if (cursor.moveToNext()) cursor.getString(nameIndex) else null }.any { it == "likes" }
        }
        if (!hasLikes) db.execSQL("ALTER TABLE account_collection_items ADD COLUMN likes INTEGER")
        db.execSQL("DELETE FROM account_collection_items")
        db.execSQL("DELETE FROM account_collection_pages")
    }
}

/** Каталог коллекций: добавляем число просмотров; страницы — короткий кэш, сбрасываем. */
internal val MIGRATION_63_64 = object : Migration(63, 64) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE collection_catalog_items ADD COLUMN views INTEGER NOT NULL DEFAULT 0")
        db.execSQL("DELETE FROM collection_catalog_items")
        db.execSQL("DELETE FROM collection_catalog_pages")
    }
}

/** Главная: карточки коллекций показывают три постера, лайки и просмотры; кэш ленты сбрасываем. */
internal val MIGRATION_64_65 = object : Migration(64, 65) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE home_feed_items ADD COLUMN collectionPosterUrls TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE home_feed_items ADD COLUMN collectionLikes INTEGER")
        db.execSQL("ALTER TABLE home_feed_items ADD COLUMN collectionViews INTEGER")
        db.execSQL("DELETE FROM home_feed_items")
        db.execSQL("DELETE FROM home_feed_caches")
    }
}

/** Коллекция: автор (ник и аватар) и число комментариев; кэш деталей сбрасываем. */
internal val MIGRATION_65_66 = object : Migration(65, 66) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE collection_details ADD COLUMN ownerNickname TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE collection_details ADD COLUMN ownerAvatarUrl TEXT")
        db.execSQL("ALTER TABLE collection_details ADD COLUMN commentsCount INTEGER NOT NULL DEFAULT 0")
        db.execSQL("DELETE FROM collection_details")
        db.execSQL("DELETE FROM collection_anime_items")
    }
}

/** Описание тайтла в выдаче каталога и в коллекции; кэши сбрасываем, чтобы они заполнились с описанием. */
internal val MIGRATION_66_67 = object : Migration(66, 67) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE search_items ADD COLUMN description TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN description TEXT NOT NULL DEFAULT ''")
        db.execSQL("DELETE FROM search_items")
        db.execSQL("DELETE FROM search_pages")
        db.execSQL("DELETE FROM collection_details")
        db.execSQL("DELETE FROM collection_anime_items")
    }
}

/**
 * Все версии постера в кэше каталога, тайтлов коллекций, расписания и подписок (раньше одна ссылка):
 * по ним выбирается версия под настройку качества и запасная при ошибке загрузки. Кэши
 * сбрасываем, чтобы они заполнились заново.
 */
internal val MIGRATION_67_68 = object : Migration(67, 68) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE search_items ADD COLUMN posterSmallUrl TEXT")
        db.execSQL("ALTER TABLE search_items ADD COLUMN posterMediumUrl TEXT")
        db.execSQL("ALTER TABLE search_items ADD COLUMN posterBigUrl TEXT")
        db.execSQL("ALTER TABLE search_items ADD COLUMN posterFullsizeUrl TEXT")
        db.execSQL("ALTER TABLE search_items ADD COLUMN posterMegaUrl TEXT")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN posterSmallUrl TEXT")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN posterMediumUrl TEXT")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN posterBigUrl TEXT")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN posterFullsizeUrl TEXT")
        db.execSQL("ALTER TABLE collection_anime_items ADD COLUMN posterMegaUrl TEXT")
        db.execSQL("ALTER TABLE anime_schedule_items ADD COLUMN posterSmallUrl TEXT")
        db.execSQL("ALTER TABLE anime_schedule_items ADD COLUMN posterMediumUrl TEXT")
        db.execSQL("ALTER TABLE anime_schedule_items ADD COLUMN posterBigUrl TEXT")
        db.execSQL("ALTER TABLE anime_schedule_items ADD COLUMN posterFullsizeUrl TEXT")
        db.execSQL("ALTER TABLE anime_schedule_items ADD COLUMN posterMegaUrl TEXT")
        db.execSQL("ALTER TABLE account_video_subscriptions ADD COLUMN posterSmallUrl TEXT")
        db.execSQL("ALTER TABLE account_video_subscriptions ADD COLUMN posterMediumUrl TEXT")
        db.execSQL("ALTER TABLE account_video_subscriptions ADD COLUMN posterBigUrl TEXT")
        db.execSQL("ALTER TABLE account_video_subscriptions ADD COLUMN posterFullsizeUrl TEXT")
        db.execSQL("ALTER TABLE account_video_subscriptions ADD COLUMN posterMegaUrl TEXT")
        db.execSQL("DELETE FROM search_items")
        db.execSQL("DELETE FROM search_pages")
        db.execSQL("DELETE FROM collection_details")
        db.execSQL("DELETE FROM collection_anime_items")
        db.execSQL("DELETE FROM anime_schedule_items")
        db.execSQL("DELETE FROM anime_schedule_caches")
        db.execSQL("DELETE FROM account_video_subscriptions")
        db.execSQL("DELETE FROM account_video_subscription_caches")
    }
}

/**
 * Язык-независимый вид типа тайтла в порядке просмотра (`typeKind`) — по нему рисуется значок на
 * таймлайне франшизы. У уже закэшированных записей остаётся null до следующего обновления тайтла.
 */
internal val MIGRATION_68_69 = object : Migration(68, 69) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE anime_viewing_order ADD COLUMN typeKind TEXT")
    }
}

/**
 * Тайминги опенинга/эндинга в записи загрузки: автопропуск работает у скачанных серий без сети.
 * У уже скачанных серий остаются null.
 */
internal val MIGRATION_69_70 = object : Migration(69, 70) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN openingStartMs INTEGER")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN openingEndMs INTEGER")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN endingStartMs INTEGER")
        db.execSQL("ALTER TABLE video_downloads ADD COLUMN endingEndMs INTEGER")
    }
}

/**
 * Название и id тайтла/поста в закэшированных уведомлениях: экран комментариев из уведомления
 * показывает, к чему они относятся. У уже закэшированных записей остаются null до обновления ленты.
 */
internal val MIGRATION_70_71 = object : Migration(70, 71) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE account_notifications ADD COLUMN subjectTitle TEXT")
        db.execSQL("ALTER TABLE account_notifications ADD COLUMN animeId INTEGER")
    }
}
