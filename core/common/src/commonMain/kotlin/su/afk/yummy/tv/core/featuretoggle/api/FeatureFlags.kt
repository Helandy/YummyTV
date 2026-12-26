package su.afk.yummy.tv.core.featuretoggle.api

object FeatureFlags {
    val all: Set<FeatureFlag<*>> = emptySet()

    val minSupportedAppVersion = FeatureFlag.StringFlag(
        key = "app_min_supported_version",
        defaultValue = "",
    )

    /** Адресное объявление в JSON с условием по установленной версии приложения. */
    val announcementV2 = FeatureFlag.StringFlag(
        key = "announcement_v2",
        defaultValue = "",
    )

    /** Версия/идентификатор объявления. Смена значения снова показывает диалог всем. Пустой = выключено. */
    val announcementId = FeatureFlag.StringFlag(
        key = "announcement_id",
        defaultValue = "",
    )

    /** Заголовок объявления. Пустой = заголовок скрыт. */
    val announcementTitle = FeatureFlag.StringFlag(
        key = "announcement_title",
        defaultValue = "",
    )

    /** Текст объявления. Пустой = диалог не показывается. */
    val announcementMessage = FeatureFlag.StringFlag(
        key = "announcement_message",
        defaultValue = "",
    )

    /** Текст кнопки объявления. Пустой = локальный фолбэк. */
    val announcementButton = FeatureFlag.StringFlag(
        key = "announcement_button",
        defaultValue = "",
    )

    /** Адрес API yani (https). Пустой или совпадающий со встроенным = остаётся встроенный. Подменяются хост и порт. */
    val yaniApiBaseUrl = FeatureFlag.StringFlag(
        key = "yani_api_base_url",
        defaultValue = "",
    )

    /** Доп. строка-сообщение на главном экране (не диалог). Пустой = не показывается. */
    val statusMessage = FeatureFlag.StringFlag(
        key = "status_message_text",
        defaultValue = "",
    )

    /** Резервная прямая ссылка на APK (https), если GitHub Releases недоступен. */
    val updateFallbackApkUrl = FeatureFlag.StringFlag(
        key = "update_fallback_apk_url",
        defaultValue = "",
    )

    /** Версия резервного APK (сравнивается с текущей как обычный релиз). */
    val updateFallbackVersion = FeatureFlag.StringFlag(
        key = "update_fallback_version",
        defaultValue = "",
    )

    /** Описание изменений резервного APK. */
    val updateFallbackChangelog = FeatureFlag.StringFlag(
        key = "update_fallback_changelog",
        defaultValue = "",
    )

    /** Прямая ссылка на бета-APK (https) для бета-канала (при недоступности GitHub или более новой версии). */
    val updateFallbackBetaApkUrl = FeatureFlag.StringFlag(
        key = "update_fallback_beta_apk_url",
        defaultValue = "",
    )

    /** Версия бета-APK из Varioqub (можно указывать без `-beta`, например `2.1`). */
    val updateFallbackBetaVersion = FeatureFlag.StringFlag(
        key = "update_fallback_beta_version",
        defaultValue = "",
    )

    /** Описание изменений бета-APK из Varioqub. */
    val updateFallbackBetaChangelog = FeatureFlag.StringFlag(
        key = "update_fallback_beta_changelog",
        defaultValue = "",
    )

    /**
     * Переопределение базового URL статического S3/CDN-зеркала (`yummytv.s3MirrorBaseUrl`, `https://…` или `http://…`;
     * допускается несколько URL через запятую). Пустое или некорректное значение = остаётся встроенное из сборки.
     */
    val s3MirrorBaseUrl = FeatureFlag.StringFlag(
        key = "s3_mirror_base_url",
        defaultValue = "",
    )

    /**
     * Переопределение значения секретного WAF-заголовка для статического S3/R2-зеркала (`yummytv.s3MirrorToken`).
     * Пустое значение = остаётся встроенное из сборки.
     */
    val s3MirrorToken = FeatureFlag.StringFlag(
        key = "s3_mirror_token",
        defaultValue = "",
    )
}
