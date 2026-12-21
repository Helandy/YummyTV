plugins {
    id("yummytv.android.library.compose")
}

val appVersionName = providers.gradleProperty("yummytv.versionName").get()

android {
    namespace = "su.afk.yummy.tv.feature.settings.ui.mobile"
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "HAS_MOVY", (findProject(":source:movy:data") != null).toString())
        buildConfigField("String", "VERSION_NAME", "\"$appVersionName\"")
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))
    implementation(project(":core:preferences"))
    implementation(project(":core:utils"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:settings:ui-common-android"))

    implementation(libs.bundles.compose.screen)
    implementation(libs.bundles.navigation.serialization)

    implementation(libs.androidx.material.icons.extended)

    debugImplementation(libs.compose.uiTest.manifest)
    androidTestImplementation(libs.kotlinx.collections.immutable)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.compose.uiTest.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
}
