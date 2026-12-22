plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.catalog.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            api(libs.bundles.navigation.serialization)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
