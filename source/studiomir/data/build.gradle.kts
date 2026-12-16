plugins {
    id("yummytv.android.library")
    alias(libs.plugins.kotlinSerialization)
}

android {
    namespace = "su.afk.yummy.tv.source.studiomir.data"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:studiomir:domain"))
    implementation(project(":source:availability:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:utils"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:player:domain"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test.network)
}
