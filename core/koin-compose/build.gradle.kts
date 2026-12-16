plugins {
    id("yummytv.android.library.compose")
}

android {
    namespace = "su.afk.yummy.tv.core.di"
}

dependencies {
    implementation(libs.koinCore)
    implementation(libs.bundles.compose.core)
    api(libs.androidx.lifecycle.viewmodelCompose)
}
