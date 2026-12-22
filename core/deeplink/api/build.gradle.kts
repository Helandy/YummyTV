plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.deeplink.api"
}

dependencies {
    implementation(project(":core:common"))
    api(libs.jetbrains.navigation3.ui)
}
