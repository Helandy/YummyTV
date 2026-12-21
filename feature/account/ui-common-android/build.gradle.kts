plugins {
    id("yummytv.android.library.compose")
}

android {
    namespace = "su.afk.yummy.tv.feature.account.ui.common.android"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:utils"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:account:presentation"))

    implementation(libs.bundles.compose.core)
    api(libs.kotlinx.collections.immutable)
}
