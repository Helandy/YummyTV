plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.tv"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:tv:api"))

    implementation(project(":core:analytics"))
    implementation(project(":core:preferences"))
    implementation(project(":core:storage"))
    implementation(project(":core:utils"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.tvprovider)
    implementation(libs.work.runtime.ktx)
}
