plugins {
    id("yummytv.android.library.compose")
}

android {
    namespace = "su.afk.yummy.tv.feature.main.ui.mobile"
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:analytics"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:utils"))
    implementation(libs.coil.compose)
    implementation(project(":feature:account:api"))
    implementation(project(":feature:bloggers:api"))
    implementation(project(":feature:collection:api"))
    implementation(project(":feature:comments:api"))
    implementation(project(":feature:community:api"))
    implementation(project(":feature:commonScreen:api"))
    implementation(project(":feature:details:api"))
    implementation(project(":feature:faq:api"))
    implementation(project(":feature:glossary:api"))
    implementation(project(":feature:home:api"))
    implementation(project(":feature:home:ui-mobile"))
    implementation(project(":feature:library:api"))
    implementation(project(":feature:library:ui-mobile"))
    implementation(project(":feature:main:api"))
    implementation(project(":feature:main:presentation"))
    implementation(project(":feature:messages:api"))
    implementation(project(":feature:pages:api"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:playersetup:api"))
    implementation(project(":feature:posts:api"))
    implementation(project(":feature:reviews:api"))
    implementation(project(":feature:schedule:api"))
    implementation(project(":feature:schedule:ui-mobile"))
    implementation(project(":feature:catalog:api"))
    implementation(project(":feature:catalog:ui-mobile"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:update:api"))
    implementation(project(":feature:video-download:api"))
    implementation(project(":feature:watch-later:api"))

    implementation(libs.bundles.compose.core)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.jetbrains.navigation3.ui)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.compose.material3.adaptive)
    implementation(libs.compose.material3.adaptive.navigation3)
    implementation(libs.compose.material3.navigationSuite)
    implementation(libs.androidx.material.icons.extended)

    testImplementation(libs.junit)

    debugImplementation(libs.compose.uiTest.manifest)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.compose.uiTest.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
}
