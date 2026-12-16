plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.source.moon.data"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:moon:domain"))
    implementation(project(":core:network"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
