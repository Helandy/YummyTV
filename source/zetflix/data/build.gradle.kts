plugins {
    id("yummytv.android.library")
}

android {
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    namespace = "su.afk.yummy.tv.source.zetflix.data"
}

dependencies {
    implementation(libs.koinCore)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation(libs.media3.exoplayer.hls)
    implementation(project(":source:zetflix:domain"))
    implementation(project(":source:availability:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:utils"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:player:domain"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}

// Сквозной тест использует реальные зеркала только в сборках с подключенным S3.
findProject(":external:s3mirror")?.let { mirror ->
    android.sourceSets.getByName("androidTest").kotlin.srcDir("src/mirrorTest/kotlin")
    dependencies {
        androidTestImplementation(mirror)
        androidTestImplementation(libs.ktor.client.okhttp)
    }
}
