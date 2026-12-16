plugins {
    id("yummytv.android.library")
    alias(libs.plugins.kotlinSerialization)
}

android {
    namespace = "su.afk.yummy.tv.source.anime4k.data"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:anime4k:domain"))
    implementation(project(":source:availability:domain"))
    implementation(project(":core:featuretoggle"))
    implementation(project(":core:model"))
    implementation(project(":core:utils"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:player:domain"))

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
