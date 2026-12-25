plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.deeplink"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:deeplink:api"))

    implementation(project(":core:navigation"))
    implementation(libs.jetbrains.navigation3.ui)
}
