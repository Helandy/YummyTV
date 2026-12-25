plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.analytics"
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    api(project(":core:common"))
    implementation(project(":core:model"))
    implementation(libs.koinCore)
    implementation(libs.appmetrica.analytics)
    implementation(libs.ktor.client.core)
    implementation(libs.kotlinx.coroutines.android)
}
