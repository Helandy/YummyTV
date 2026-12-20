plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.watchlater.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            api(libs.bundles.navigation.serialization)
        }
    }
}
