plugins {
    id("yummytv.android.library.compose")
}

android { namespace = "su.afk.yummy.tv.feature.bloggers.ui.tv" }

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":feature:bloggers:api"))
    implementation(project(":feature:bloggers:presentation"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:utils"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.bundles.compose.screen)
    implementation(libs.bundles.coil.full)
    implementation(libs.androidx.material.icons.extended)
}
