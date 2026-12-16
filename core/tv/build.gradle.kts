plugins {
    id("yummytv.android.library")
    id("yummytv.android.hilt")
}

android {
    namespace = "su.afk.yummy.tv.core.tv"
}

dependencies {
    api(project(":core:tv:api"))

    implementation(project(":core:analytics"))
    implementation(project(":core:preferences"))
    implementation(project(":core:storage"))
    implementation(project(":core:utils"))
    implementation(libs.androidx.core.ktx)
    // Already used by the app; reuse its network client and AVIF decoder.
    implementation(libs.okhttp)
    implementation(libs.libavif.android)
    implementation(libs.androidx.tvprovider)
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    testImplementation(libs.junit)
    add("ksp", libs.hilt.work.compiler)
}
