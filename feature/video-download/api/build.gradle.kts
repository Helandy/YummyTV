plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.videodownload.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            api(libs.bundles.navigation.serialization)
        }
        androidMain.dependencies {
            api(libs.media3.datasource)
        }
    }
}
