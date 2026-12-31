import su.afk.yummy.tv.buildlogic.buildConfigSecret

plugins {
    alias(libs.plugins.ksp)
    id("yummytv.android.application")
    id("yummytv.android.application.baselineprofile")
}

val baseApplicationId = providers.gradleProperty("yummytv.applicationId").get()
val appVersionName = providers.gradleProperty("yummytv.versionName").get()
val appVersionCode = providers.gradleProperty("yummytv.versionCode").get().toInt()

android {
    sourceSets.getByName("test").kotlin.srcDir("../config/kmp-tests")
    namespace = "su.afk.yummy.tv"

    defaultConfig {
        applicationId = baseApplicationId
        targetSdk = libs.versions.android.compileSdk.get().toInt()

        versionName = appVersionName
        versionCode = appVersionCode

        // Только языки приложения: строки библиотек (play-services, media3, appcompat) на остальных не нужны
        androidResources {
            localeFilters += listOf("en", "ru", "uk")
        }

        buildConfigField("String", "APPMETRICA_API_KEY", buildConfigSecret("yummytv.appmetricaApiKey"))
        buildConfigField("String", "VARIOQUB_CLIENT_ID", buildConfigSecret("yummytv.varioqubClientId"))
    }

    signingConfigs {
        val keystoreFilePath = providers.environmentVariable("YUMMYTV_KEYSTORE_FILE").orNull
        if (!keystoreFilePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystoreFilePath)
                storePassword = providers.environmentVariable("YUMMYTV_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.environmentVariable("YUMMYTV_KEY_ALIAS").orNull
                keyPassword = providers.environmentVariable("YUMMYTV_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "search_suggest_authority", "$baseApplicationId.debug.search")

            isMinifyEnabled = false
        }

        release {
            isDebuggable = false
            resValue("string", "search_suggest_authority", "$baseApplicationId.search")
            signingConfig = signingConfigs.findByName("release")

            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }

        // Релизная сборка (R8 + shrinkResources), но подписанная debug-ключом —
        // чтобы можно было ставить и проверять результат минификации без релизного keystore.
        create("releaseDebug") {
            initWith(getByName("release"))
            applicationIdSuffix = ".releasedebug"
            resValue("string", "search_suggest_authority", "$baseApplicationId.releasedebug.search")
            signingConfig = signingConfigs.getByName("debug")
            // библиотечные модули этого типа не объявляют — берём их release-вариант
            matchingFallbacks += listOf("release")
        }
    }
    buildFeatures {
        buildConfig = true
        resValues = true
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val fileName = "YummyTV-${output.versionName.orNull ?: "1.0"}-${variant.buildType}.apk"
            (output as? com.android.build.api.variant.impl.VariantOutputImpl)?.outputFileName?.set(fileName)
        }
    }

    // mapping.txt R8 лежит в build/outputs/mapping/<variant> и затирается следующей сборкой.
    // Копируем его в app/mappings/<версия>-<код>/<тип>/, чтобы mapping каждой версии сохранялся
    // отдельно и им можно было расшифровать крэши AppMetrica этой версии.
    onVariants { variant ->
        if (variant.buildType == "debug") return@onVariants
        val capitalized = variant.name.replaceFirstChar { it.uppercase() }
        val saveMapping = tasks.register<Copy>("save${capitalized}Mapping") {
            from(variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.OBFUSCATION_MAPPING_FILE))
            into(layout.projectDirectory.dir("mappings/$appVersionName-$appVersionCode/${variant.name}"))
        }
        tasks.matching { it.name == "assemble$capitalized" || it.name == "bundle$capitalized" }
            .configureEach { finalizedBy(saveMapping) }
    }
}

dependencies {
    // Точка сборки графа Koin.
    implementation(project(":feature:account:presentation"))
    implementation(project(":feature:bloggers:domain"))
    implementation(project(":feature:bloggers:presentation"))
    implementation(project(":feature:catalog:presentation"))
    implementation(project(":feature:collection:domain"))
    implementation(project(":feature:collection:presentation"))
    implementation(project(":feature:comments:domain"))
    implementation(project(":feature:comments:presentation"))
    implementation(project(":feature:community:presentation"))
    implementation(project(":feature:details:presentation"))
    implementation(project(":feature:faq:presentation"))
    implementation(project(":feature:glossary:presentation"))
    implementation(project(":feature:home:presentation"))
    implementation(project(":feature:library:domain"))
    implementation(project(":feature:main:data"))
    implementation(project(":feature:main:presentation"))
    implementation(project(":feature:messages:domain"))
    implementation(project(":feature:messages:presentation"))
    implementation(project(":feature:pages:domain"))
    implementation(project(":feature:pages:presentation"))
    implementation(project(":feature:player:domain"))
    implementation(project(":feature:player:presentation"))
    implementation(project(":feature:player:ui-common-android"))
    implementation(project(":feature:playersetup:presentation"))
    implementation(project(":feature:posts:domain"))
    implementation(project(":feature:posts:presentation"))
    implementation(project(":feature:reviews:presentation"))
    implementation(project(":feature:schedule:presentation"))
    implementation(project(":feature:settings:data"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:update:domain"))
    implementation(project(":feature:video-download:presentation"))
    implementation(project(":feature:watch-later:presentation"))
    implementation(project(":feature:watching:domain"))
    findProject(":source:ailiberty:domain")?.let { implementation(it) }
    findProject(":source:amedia:domain")?.let { implementation(it) }
    findProject(":source:aniboom:domain")?.let { implementation(it) }
    findProject(":source:anidub:domain")?.let { implementation(it) }
    findProject(":source:anilibria:domain")?.let { implementation(it) }
    findProject(":source:anime4k:domain")?.let { implementation(it) }
    findProject(":source:animebesst:domain")?.let { implementation(it) }
    findProject(":source:animeon:domain")?.let { implementation(it) }
    findProject(":source:animevost:domain")?.let { implementation(it) }
    findProject(":source:anistar:domain")?.let { implementation(it) }
    findProject(":source:ashdi:domain")?.let { implementation(it) }
    findProject(":source:availability:domain")?.let { implementation(it) }
    findProject(":source:collaps:domain")?.let { implementation(it) }
    findProject(":source:dreamerscast:domain")?.let { implementation(it) }
    findProject(":source:fenix:domain")?.let { implementation(it) }
    findProject(":source:moon:domain")?.let { implementation(it) }
    findProject(":source:sameband:domain")?.let { implementation(it) }
    findProject(":source:studiomir:domain")?.let { implementation(it) }
    findProject(":source:torrent:domain")?.let { implementation(it) }
    findProject(":source:zetflix:domain")?.let { implementation(it) }
    implementation(libs.koinCore)
    // Необязательный источник «4K»: нет каталога source/anime4k, нет и зависимости.
    findProject(":source:anime4k:data")?.let { implementation(it) }
    // Необязательный источник «Торренты» (TorrServer + JacRed/Jackett): нет каталога source/torrent, нет и зависимости.
    findProject(":source:torrent:data")?.let { implementation(it) }
    // Необязательный источник «AiLiberty» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:availability:data")?.let { implementation(it) }
    findProject(":source:ailiberty:data")?.let { implementation(it) }
    // Необязательный источник «AniDub» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:anidub:data")?.let { implementation(it) }
    // Необязательный источник «Sameband» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:sameband:data")?.let { implementation(it) }
    // Необязательный источник «Studio MIR» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:studiomir:data")?.let { implementation(it) }
    // Общий разбор плеера Ashdi для AnimeON и Mikai: нет каталога source/ashdi, нет и зависимости.
    findProject(":source:ashdi:data")?.let { implementation(it) }
    // Общий разбор плеера Fenix для AnimeON и Mikai: нет каталога source/fenix, нет и зависимости.
    findProject(":source:fenix:data")?.let { implementation(it) }
    // Общий разбор плеера Moon для AnimeON и Mikai: нет каталога source/moon, нет и зависимости.
    findProject(":source:moon:data")?.let { implementation(it) }
    // Необязательный источник «AnimeON» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:animeon:data")?.let { implementation(it) }
    // Необязательный источник «AnimeVost» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:animevost:data")?.let { implementation(it) }
    // Необязательный источник «Mikai» (нужны source/availability, source/ashdi, source/fenix и source/moon): нет каталога, нет и зависимости.
    findProject(":source:movy:data")?.let { implementation(it) }
    findProject(":source:mikai:data")?.let { implementation(it) }
    // Необязательный источник «Animebesst» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:animebesst:data")?.let { implementation(it) }
    // Необязательный источник «Dream Cast» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:dreamerscast:data")?.let { implementation(it) }
    // Необязательный источник «AniBoom»: нет каталога source/aniboom, нет и зависимости.
    findProject(":source:aniboom:data")?.let { implementation(it) }
    // Необязательный источник «AniStar»: нет каталога source/anistar, нет и зависимости.
    findProject(":source:anistar:data")?.let { implementation(it) }
    // Необязательный источник «Amedia»: нет каталога source/amedia, нет и зависимости.
    findProject(":source:amedia:data")?.let { implementation(it) }
    // Необязательный источник «AniLibria»: нет каталога source/anilibria, нет и зависимости.
    findProject(":source:anilibria:data")?.let { implementation(it) }
    // Необязательный источник «Collaps» (нужен source/availability): нет каталога, нет и зависимости.
    findProject(":source:collaps:data")?.let { implementation(it) }
    findProject(":source:zetflix:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Kodik»: нет каталога source/kodik, нет и зависимости.
    findProject(":source:kodik:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Alloha»: нет каталога source/alloha, нет и зависимости.
    findProject(":source:alloha:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «CVH»: нет каталога source/cvh, нет и зависимости.
    findProject(":source:cvh:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «VK Видео»: нет каталога source/vk, нет и зависимости.
    findProject(":source:vk:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Rutube»: нет каталога source/rutube, нет и зависимости.
    findProject(":source:rutube:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Sibnet»: нет каталога source/sibnet, нет и зависимости.
    findProject(":source:sibnet:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Aksor»: нет каталога source/aksor, нет и зависимости.
    findProject(":source:aksor:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «Zedfilm»: нет каталога source/zedfilm, нет и зависимости.
    findProject(":source:zedfilm:data")?.let { implementation(it) }
    // Необязательный экстрактор балансера «YummyPlayer»: нет каталога source/yummyplayer, нет и зависимости.
    findProject(":source:yummyplayer:data")?.let { implementation(it) }
    // Необязательный источник «Tenrai» (пометки филлер/рекап): нет каталога external/tenrai, нет и зависимости.
    findProject(":external:tenrai")?.let { implementation(it) }
    // Необязательный модуль «S3/CDN-зеркало»: нет каталога external/s3mirror, нет и зависимости.
    findProject(":external:s3mirror")?.let { implementation(it) }
    // Необязательный модуль «OpenSubtitles» (поиск субтитров): нет каталога external/opensubtitles, нет и зависимости.
    findProject(":external:opensubtitles")?.let { implementation(it) }

    implementation(project(":core:analytics"))
    implementation(project(":core:deeplink"))
    implementation(project(":core:deeplink:api"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:error"))
    implementation(project(":core:navigation"))
    implementation(project(":core:network"))
    implementation(project(":core:preferences"))
    implementation(project(":core:storage"))
    implementation(project(":core:utils"))
    implementation(project(":core:thumbnail"))
    implementation(project(":core:featuretoggle"))
    implementation(project(":core:tv"))

    implementation(project(":feature:account:api"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:account:ui-mobile"))
    implementation(project(":feature:account:ui-tv"))
    implementation(project(":feature:account:data"))
    implementation(project(":feature:collection:api"))
    implementation(project(":feature:collection:ui-mobile"))
    implementation(project(":feature:collection:ui-tv"))
    implementation(project(":feature:collection:data"))
    implementation(project(":feature:comments:api"))
    implementation(project(":feature:comments:ui-mobile"))
    implementation(project(":feature:comments:ui-tv"))
    implementation(project(":feature:comments:data"))
    implementation(project(":feature:reviews:api"))
    implementation(project(":feature:reviews:data"))
    implementation(project(":feature:reviews:domain"))
    implementation(project(":feature:reviews:ui-mobile"))
    implementation(project(":feature:reviews:ui-tv"))
    implementation(project(":feature:posts:api"))
    implementation(project(":feature:posts:data"))
    implementation(project(":feature:posts:ui-mobile"))
    implementation(project(":feature:posts:ui-tv"))
    implementation(project(":feature:messages:api"))
    implementation(project(":feature:messages:data"))
    implementation(project(":feature:messages:ui-mobile"))
    implementation(project(":feature:bloggers:api"))
    implementation(project(":feature:bloggers:data"))
    implementation(project(":feature:bloggers:ui-mobile"))
    implementation(project(":feature:bloggers:ui-tv"))
    implementation(project(":feature:commonScreen:presentation"))
    implementation(project(":feature:details:api"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:details:ui-mobile"))
    implementation(project(":feature:details:ui-tv"))
    implementation(project(":feature:details:data"))
    implementation(project(":feature:faq:api"))
    implementation(project(":feature:faq:ui-mobile"))
    implementation(project(":feature:glossary:api"))
    implementation(project(":feature:glossary:ui-mobile"))
    implementation(project(":feature:pages:api"))
    implementation(project(":feature:pages:data"))
    implementation(project(":feature:pages:ui-mobile"))
    implementation(project(":feature:community:api"))
    implementation(project(":feature:community:ui-mobile"))
    implementation(project(":feature:home:api"))
    implementation(project(":feature:home:domain"))
    implementation(project(":feature:home:ui-mobile"))
    implementation(project(":feature:home:ui-tv"))
    implementation(project(":feature:home:data"))
    implementation(project(":feature:library:api"))
    implementation(project(":feature:library:data"))
    implementation(project(":feature:library:presentation"))
    implementation(project(":feature:library:ui-mobile"))
    implementation(project(":feature:library:ui-tv"))
    implementation(project(":feature:main:api"))
    implementation(project(":feature:main:ui-mobile"))
    implementation(project(":feature:main:ui-tv"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:player:ui-mobile"))
    implementation(project(":feature:player:ui-tv"))
    implementation(project(":feature:player:data"))
    implementation(project(":feature:player:extractor"))
    implementation(project(":feature:schedule:domain"))
    implementation(project(":feature:schedule:api"))
    implementation(project(":feature:schedule:ui-mobile"))
    implementation(project(":feature:schedule:ui-tv"))
    implementation(project(":feature:schedule:data"))
    implementation(project(":feature:catalog:api"))
    implementation(project(":feature:catalog:android"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":feature:catalog:ui-mobile"))
    implementation(project(":feature:catalog:ui-tv"))
    implementation(project(":feature:catalog:data"))
    implementation(project(":feature:playersetup:api"))
    implementation(project(":feature:playersetup:ui-mobile"))
    implementation(project(":feature:playersetup:ui-tv"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:ui-mobile"))
    implementation(project(":feature:settings:ui-tv"))
    implementation(project(":feature:video-download:api"))
    implementation(project(":feature:video-download:data"))
    implementation(project(":feature:video-download:domain"))
    implementation(project(":feature:video-download:ui-mobile"))
    implementation(project(":feature:watch-later:api"))
    implementation(project(":feature:watch-later:data"))
    implementation(project(":feature:watch-later:domain"))
    implementation(project(":feature:watch-later:ui-mobile"))
    implementation(project(":feature:update:api"))
    implementation(project(":feature:update:data"))
    implementation(project(":feature:update:presentation"))
    implementation(project(":feature:update:ui-common-android"))

    implementation(libs.bundles.coil.full)
    implementation(libs.libavif.android)
    implementation(libs.ktor.client.okhttp)
    // manifest ссылается на классы Cast/mediarouter напрямую, implementation в feature:player их не пробрасывает
    implementation(libs.media3.cast)

    implementation(libs.androidx.tvprovider)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.compose)
    implementation(libs.bundles.compose.core)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.work.runtime.ktx)
    implementation(libs.androidx.core.ktx)
    implementation(libs.glance.appwidget)
    implementation(libs.androidx.appcompat)
    // APK ставится мимо Play (самообновление) — без profileinstaller профиль не применится
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.tracing.ktx)

    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.appfunctions.runtime)
    add("ksp", libs.androidx.appfunctions.compiler)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}

// В индекс попадают только подключённые Gradle-модули, включая необязательные источники.
val koinModules = buildList {
    add("su.afk.yummy.tv.di.app.appModule")
    add("su.afk.yummy.tv.di.core.analytics.coreAnalyticsModule")
    add("su.afk.yummy.tv.di.core.deeplink.coreDeeplinkModule")
    add("su.afk.yummy.tv.di.core.error.coreErrorModule")
    add("su.afk.yummy.tv.di.core.featuretoggle.coreFeaturetoggleModule")
    add("su.afk.yummy.tv.di.core.navigation.coreNavigationModule")
    add("su.afk.yummy.tv.di.core.network.coreNetworkModule")
    add("su.afk.yummy.tv.di.core.preferences.corePreferencesModule")
    add("su.afk.yummy.tv.di.core.storage.coreStorageModule")
    add("su.afk.yummy.tv.di.core.tv.coreTvModule")
    add("su.afk.yummy.tv.di.core.utils.coreUtilsModule")
    if (findProject(":external:opensubtitles") !=
        null
    ) {
        add("su.afk.yummy.tv.di.external.opensubtitles.externalOpensubtitlesModule")
    }
    if (findProject(":external:s3mirror") != null) add("su.afk.yummy.tv.di.external.s3mirror.externalS3mirrorModule")
    if (findProject(":external:tenrai") != null) add("su.afk.yummy.tv.di.external.tenrai.externalTenraiModule")
    add("su.afk.yummy.tv.di.feature.account.data.featureAccountDataModule")
    add("su.afk.yummy.tv.di.feature.account.domain.featureAccountDomainModule")
    add("su.afk.yummy.tv.feature.account.di.featureAccountPresentationModule")
    add("su.afk.yummy.tv.feature.account.ui.mobile.di.featureAccountUiMobileModule")
    add("su.afk.yummy.tv.feature.account.ui.tv.di.featureAccountUiTvModule")
    add("su.afk.yummy.tv.di.feature.bloggers.data.featureBloggersDataModule")
    add("su.afk.yummy.tv.di.feature.bloggers.domain.featureBloggersDomainModule")
    add("su.afk.yummy.tv.feature.bloggers.di.featureBloggersPresentationModule")
    add("su.afk.yummy.tv.feature.bloggers.ui.mobile.di.featureBloggersUiMobileModule")
    add("su.afk.yummy.tv.feature.bloggers.ui.tv.di.featureBloggersUiTvModule")
    add("su.afk.yummy.tv.di.feature.catalog.android.featureCatalogAndroidModule")
    add("su.afk.yummy.tv.di.feature.catalog.data.featureCatalogDataModule")
    add("su.afk.yummy.tv.di.feature.catalog.domain.featureCatalogDomainModule")
    add("su.afk.yummy.tv.feature.catalog.di.featureCatalogPresentationModule")
    add("su.afk.yummy.tv.feature.catalog.ui.mobile.di.featureCatalogUiMobileModule")
    add("su.afk.yummy.tv.feature.catalog.ui.tv.di.featureCatalogUiTvModule")
    add("su.afk.yummy.tv.di.feature.collection.data.featureCollectionDataModule")
    add("su.afk.yummy.tv.di.feature.collection.domain.featureCollectionDomainModule")
    add("su.afk.yummy.tv.feature.collection.di.featureCollectionPresentationModule")
    add("su.afk.yummy.tv.feature.collection.ui.mobile.di.featureCollectionUiMobileModule")
    add("su.afk.yummy.tv.feature.collection.ui.tv.di.featureCollectionUiTvModule")
    add("su.afk.yummy.tv.di.feature.comments.data.featureCommentsDataModule")
    add("su.afk.yummy.tv.di.feature.comments.domain.featureCommentsDomainModule")
    add("su.afk.yummy.tv.feature.comments.di.featureCommentsPresentationModule")
    add("su.afk.yummy.tv.feature.comments.ui.mobile.di.featureCommentsUiMobileModule")
    add("su.afk.yummy.tv.feature.comments.ui.tv.di.featureCommentsUiTvModule")
    add("su.afk.yummy.tv.di.feature.commonScreen.presentation.featureCommonScreenPresentationModule")
    add("su.afk.yummy.tv.feature.community.di.featureCommunityPresentationModule")
    add("su.afk.yummy.tv.feature.community.ui.mobile.di.featureCommunityUiMobileModule")
    add("su.afk.yummy.tv.di.feature.details.data.featureDetailsDataModule")
    add("su.afk.yummy.tv.di.feature.details.domain.featureDetailsDomainModule")
    add("su.afk.yummy.tv.feature.details.di.featureDetailsPresentationModule")
    add("su.afk.yummy.tv.feature.details.ui.mobile.di.featureDetailsUiMobileModule")
    add("su.afk.yummy.tv.feature.details.ui.tv.di.featureDetailsUiTvModule")
    add("su.afk.yummy.tv.feature.faq.di.featureFaqPresentationModule")
    add("su.afk.yummy.tv.feature.faq.ui.mobile.di.featureFaqUiMobileModule")
    add("su.afk.yummy.tv.feature.glossary.di.featureGlossaryPresentationModule")
    add("su.afk.yummy.tv.feature.glossary.ui.mobile.di.featureGlossaryUiMobileModule")
    add("su.afk.yummy.tv.di.feature.home.data.featureHomeDataModule")
    add("su.afk.yummy.tv.di.feature.home.domain.featureHomeDomainModule")
    add("su.afk.yummy.tv.feature.home.di.featureHomePresentationModule")
    add("su.afk.yummy.tv.feature.home.ui.mobile.di.featureHomeUiMobileModule")
    add("su.afk.yummy.tv.feature.home.ui.tv.di.featureHomeUiTvModule")
    add("su.afk.yummy.tv.di.feature.library.data.featureLibraryDataModule")
    add("su.afk.yummy.tv.di.feature.library.domain.featureLibraryDomainModule")
    add("su.afk.yummy.tv.feature.library.di.featureLibraryPresentationModule")
    add("su.afk.yummy.tv.feature.library.ui.mobile.di.featureLibraryUiMobileModule")
    add("su.afk.yummy.tv.feature.library.ui.tv.di.featureLibraryUiTvModule")
    add("su.afk.yummy.tv.di.feature.main.data.featureMainDataModule")
    add("su.afk.yummy.tv.feature.main.di.featureMainPresentationModule")
    add("su.afk.yummy.tv.feature.main.ui.mobile.di.featureMainUiMobileModule")
    add("su.afk.yummy.tv.feature.main.ui.tv.di.featureMainUiTvModule")
    add("su.afk.yummy.tv.di.feature.messages.data.featureMessagesDataModule")
    add("su.afk.yummy.tv.di.feature.messages.domain.featureMessagesDomainModule")
    add("su.afk.yummy.tv.feature.messages.di.featureMessagesPresentationModule")
    add("su.afk.yummy.tv.feature.messages.ui.mobile.di.featureMessagesUiMobileModule")
    add("su.afk.yummy.tv.di.feature.pages.data.featurePagesDataModule")
    add("su.afk.yummy.tv.di.feature.pages.domain.featurePagesDomainModule")
    add("su.afk.yummy.tv.feature.pages.di.featurePagesPresentationModule")
    add("su.afk.yummy.tv.feature.pages.ui.mobile.di.featurePagesUiMobileModule")
    add("su.afk.yummy.tv.di.feature.player.data.featurePlayerDataModule")
    add("su.afk.yummy.tv.di.feature.player.domain.featurePlayerDomainModule")
    add("su.afk.yummy.tv.di.feature.player.extractor.featurePlayerExtractorModule")
    add("su.afk.yummy.tv.di.feature.player.presentation.featurePlayerPresentationModule")
    add("su.afk.yummy.tv.feature.player.ui.common.android.di.featurePlayerUiAndroidModule")
    add("su.afk.yummy.tv.feature.player.ui.mobile.di.featurePlayerUiMobileModule")
    add("su.afk.yummy.tv.feature.player.ui.tv.di.featurePlayerUiTvModule")
    add("su.afk.yummy.tv.di.feature.playersetup.presentation.featurePlayersetupPresentationModule")
    add("su.afk.yummy.tv.feature.playersetup.ui.mobile.di.featurePlayersetupUiMobileModule")
    add("su.afk.yummy.tv.feature.playersetup.ui.tv.di.featurePlayersetupUiTvModule")
    add("su.afk.yummy.tv.di.feature.posts.data.featurePostsDataModule")
    add("su.afk.yummy.tv.di.feature.posts.domain.featurePostsDomainModule")
    add("su.afk.yummy.tv.feature.posts.di.featurePostsPresentationModule")
    add("su.afk.yummy.tv.feature.posts.ui.mobile.di.featurePostsUiMobileModule")
    add("su.afk.yummy.tv.feature.posts.ui.tv.di.featurePostsUiTvModule")
    add("su.afk.yummy.tv.di.feature.reviews.data.featureReviewsDataModule")
    add("su.afk.yummy.tv.di.feature.reviews.domain.featureReviewsDomainModule")
    add("su.afk.yummy.tv.feature.reviews.di.featureReviewsPresentationModule")
    add("su.afk.yummy.tv.feature.reviews.ui.mobile.di.featureReviewsUiMobileModule")
    add("su.afk.yummy.tv.feature.reviews.ui.tv.di.featureReviewsUiTvModule")
    add("su.afk.yummy.tv.di.feature.schedule.data.featureScheduleDataModule")
    add("su.afk.yummy.tv.di.feature.schedule.domain.featureScheduleDomainModule")
    add("su.afk.yummy.tv.feature.schedule.di.featureSchedulePresentationModule")
    add("su.afk.yummy.tv.feature.schedule.ui.mobile.di.featureScheduleUiMobileModule")
    add("su.afk.yummy.tv.feature.schedule.ui.tv.di.featureScheduleUiTvModule")
    add("su.afk.yummy.tv.di.feature.settings.data.featureSettingsDataModule")
    add("su.afk.yummy.tv.feature.settings.di.featureSettingsPresentationModule")
    add("su.afk.yummy.tv.feature.settings.ui.mobile.di.featureSettingsUiMobileModule")
    add("su.afk.yummy.tv.feature.settings.ui.tv.di.featureSettingsUiTvModule")
    add("su.afk.yummy.tv.di.feature.update.data.featureUpdateDataModule")
    add("su.afk.yummy.tv.di.feature.update.domain.featureUpdateDomainModule")
    add("su.afk.yummy.tv.feature.update.di.featureUpdatePresentationModule")
    add("su.afk.yummy.tv.feature.update.ui.common.android.di.featureUpdateUiModule")
    add("su.afk.yummy.tv.di.feature.videodownload.data.featureVideoDownloadDataModule")
    add("su.afk.yummy.tv.di.feature.videodownload.domain.featureVideoDownloadDomainModule")
    add("su.afk.yummy.tv.feature.videodownload.di.featureVideoDownloadPresentationModule")
    add("su.afk.yummy.tv.feature.videodownload.ui.mobile.di.featureVideoDownloadUiMobileModule")
    add("su.afk.yummy.tv.di.feature.watchlater.data.featureWatchLaterDataModule")
    add("su.afk.yummy.tv.di.feature.watchlater.domain.featureWatchLaterDomainModule")
    add("su.afk.yummy.tv.feature.watchlater.di.featureWatchLaterPresentationModule")
    add("su.afk.yummy.tv.feature.watchlater.ui.mobile.di.featureWatchLaterUiMobileModule")
    add("su.afk.yummy.tv.di.feature.watching.domain.featureWatchingDomainModule")
    if (findProject(":source:ailiberty:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.ailiberty.data.sourceAilibertyDataModule")
    }
    if (findProject(":source:ailiberty:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.ailiberty.domain.sourceAilibertyDomainModule")
    }
    if (findProject(":source:aksor:data") != null) add("su.afk.yummy.tv.di.source.aksor.data.sourceAksorDataModule")
    if (findProject(":source:alloha:data") != null) add("su.afk.yummy.tv.di.source.alloha.data.sourceAllohaDataModule")
    if (findProject(":source:amedia:data") != null) add("su.afk.yummy.tv.di.source.amedia.data.sourceAmediaDataModule")
    if (findProject(":source:amedia:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.amedia.domain.sourceAmediaDomainModule")
    }
    if (findProject(":source:aniboom:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.aniboom.data.sourceAniboomDataModule")
    }
    if (findProject(":source:aniboom:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.aniboom.domain.sourceAniboomDomainModule")
    }
    if (findProject(":source:anidub:data") != null) add("su.afk.yummy.tv.di.source.anidub.data.sourceAnidubDataModule")
    if (findProject(":source:anidub:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anidub.domain.sourceAnidubDomainModule")
    }
    if (findProject(":source:anilibria:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anilibria.data.sourceAnilibriaDataModule")
    }
    if (findProject(":source:anilibria:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anilibria.domain.sourceAnilibriaDomainModule")
    }
    if (findProject(":source:anime4k:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anime4k.data.sourceAnime4kDataModule")
    }
    if (findProject(":source:anime4k:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anime4k.domain.sourceAnime4kDomainModule")
    }
    if (findProject(":source:animebesst:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animebesst.data.sourceAnimebesstDataModule")
    }
    if (findProject(":source:animebesst:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animebesst.domain.sourceAnimebesstDomainModule")
    }
    if (findProject(":source:animeon:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animeon.data.sourceAnimeonDataModule")
    }
    if (findProject(":source:animeon:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animeon.domain.sourceAnimeonDomainModule")
    }
    if (findProject(":source:animevost:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animevost.data.sourceAnimevostDataModule")
    }
    if (findProject(":source:animevost:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.animevost.domain.sourceAnimevostDomainModule")
    }
    if (findProject(":source:anistar:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anistar.data.sourceAnistarDataModule")
    }
    if (findProject(":source:anistar:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.anistar.domain.sourceAnistarDomainModule")
    }
    if (findProject(":source:ashdi:data") != null) add("su.afk.yummy.tv.di.source.ashdi.data.sourceAshdiDataModule")
    if (findProject(":source:ashdi:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.ashdi.domain.sourceAshdiDomainModule")
    }
    if (findProject(":source:availability:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.availability.data.sourceAvailabilityDataModule")
    }
    if (findProject(":source:availability:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.availability.domain.sourceAvailabilityDomainModule")
    }
    if (findProject(":source:collaps:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.collaps.data.sourceCollapsDataModule")
    }
    if (findProject(":source:collaps:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.collaps.domain.sourceCollapsDomainModule")
    }
    if (findProject(":source:cvh:data") != null) add("su.afk.yummy.tv.di.source.cvh.data.sourceCvhDataModule")
    if (findProject(":source:dreamerscast:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.dreamerscast.data.sourceDreamerscastDataModule")
    }
    if (findProject(":source:dreamerscast:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.dreamerscast.domain.sourceDreamerscastDomainModule")
    }
    if (findProject(":source:fenix:data") != null) add("su.afk.yummy.tv.di.source.fenix.data.sourceFenixDataModule")
    if (findProject(":source:fenix:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.fenix.domain.sourceFenixDomainModule")
    }
    if (findProject(":source:kodik:data") != null) add("su.afk.yummy.tv.di.source.kodik.data.sourceKodikDataModule")
    if (findProject(":source:mikai:data") != null) add("su.afk.yummy.tv.di.source.mikai.data.sourceMikaiDataModule")
    if (findProject(":source:moon:data") != null) add("su.afk.yummy.tv.di.source.moon.data.sourceMoonDataModule")
    if (findProject(":source:moon:domain") != null) add("su.afk.yummy.tv.di.source.moon.domain.sourceMoonDomainModule")
    if (findProject(":source:movy:data") != null) add("su.afk.yummy.tv.di.source.movy.data.sourceMovyDataModule")
    if (findProject(":source:rutube:data") != null) add("su.afk.yummy.tv.di.source.rutube.data.sourceRutubeDataModule")
    if (findProject(":source:sameband:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.sameband.data.sourceSamebandDataModule")
    }
    if (findProject(":source:sameband:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.sameband.domain.sourceSamebandDomainModule")
    }
    if (findProject(":source:sibnet:data") != null) add("su.afk.yummy.tv.di.source.sibnet.data.sourceSibnetDataModule")
    if (findProject(":source:studiomir:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.studiomir.data.sourceStudiomirDataModule")
    }
    if (findProject(":source:studiomir:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.studiomir.domain.sourceStudiomirDomainModule")
    }
    if (findProject(":source:torrent:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.torrent.data.sourceTorrentDataModule")
    }
    if (findProject(":source:torrent:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.torrent.domain.sourceTorrentDomainModule")
    }
    if (findProject(":source:vk:data") != null) add("su.afk.yummy.tv.di.source.vk.data.sourceVkDataModule")
    if (findProject(":source:yummyplayer:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.yummyplayer.data.sourceYummyplayerDataModule")
    }
    if (findProject(":source:zedfilm:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.zedfilm.data.sourceZedfilmDataModule")
    }
    if (findProject(":source:zetflix:data") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.zetflix.data.sourceZetflixDataModule")
    }
    if (findProject(":source:zetflix:domain") !=
        null
    ) {
        add("su.afk.yummy.tv.di.source.zetflix.domain.sourceZetflixDomainModule")
    }
}

val generateKoinGraph = tasks.register<su.afk.yummy.tv.buildlogic.KoinGraphTask>("generateKoinGraph") {
    modules.set(koinModules)
    outputDirectory.set(layout.buildDirectory.dir("generated/koin"))
}

androidComponents.onVariants { variant ->
    variant.sources.kotlin?.addGeneratedSourceDirectory(
        generateKoinGraph,
        su.afk.yummy.tv.buildlogic.KoinGraphTask::outputDirectory,
    )
}
