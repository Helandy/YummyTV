plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.tv"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:tv:api"))

    implementation(project(":core:common"))
    implementation(project(":core:preferences:api"))
    implementation(project(":core:storage:api"))
    implementation(project(":core:model"))
    implementation(libs.androidx.core.ktx)
    // Already used by the app; reuse its network client and AVIF decoder.
    implementation(libs.okhttp)
    implementation(libs.libavif.android)
    implementation(libs.androidx.tvprovider)
    implementation(libs.work.runtime.ktx)
    testImplementation(libs.junit)
}
