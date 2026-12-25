plugins {
    id("yummytv.android.library.compose")
}

android {
    namespace = "su.afk.yummy.tv.feature.player.ui.common.android"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:analytics"))
    implementation(project(":core:deeplink:api"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:preferences"))
    implementation(project(":core:utils"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:player:domain"))
    implementation(project(":feature:player:presentation"))
    api(project(":feature:player:ui-common"))
    implementation(project(":feature:video-download:api"))
    implementation(libs.bundles.media3.player)
    implementation(libs.media3.cast)
    implementation(libs.media3.effect)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.okhttp)
    implementation(libs.bundles.compose.screen)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.material.icons.extended)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
