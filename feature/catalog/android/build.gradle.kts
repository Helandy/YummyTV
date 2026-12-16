plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.feature.catalog.android"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:catalog:api"))
    implementation(project(":feature:catalog:domain"))

    implementation(libs.kotlinx.coroutines.android)
}
