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
    implementation(libs.androidx.tvprovider)
    implementation(libs.work.runtime.ktx)
}
