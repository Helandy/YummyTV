plugins {
    id("yummytv.android.library.compose")
}

android {
    namespace = "su.afk.yummy.tv.feature.playersetup.ui.tv"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:playersetup:api"))
    implementation(project(":feature:playersetup:presentation"))

    implementation(libs.bundles.compose.screen)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.bundles.navigation.serialization)
}
