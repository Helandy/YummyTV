plugins {
    id("yummytv.android.library")
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.android.hilt")
}

android {
    namespace = "su.afk.yummy.tv.data.update"
}

dependencies {
    implementation(libs.hilt.work)
    implementation(libs.work.runtime.ktx)
    add("ksp", libs.hilt.work.compiler)

    implementation(project(":core:featuretoggle"))
    implementation(project(":core:network"))
    implementation(project(":feature:update:domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.ktor.client.core)
    implementation(libs.jsoup)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.ktor.client.mock)
    testImplementation(project(":core:testing"))
}
