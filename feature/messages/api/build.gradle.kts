plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.messages.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            implementation(libs.bundles.navigation.serialization)
            api(libs.bundles.navigation.serialization)
        }
    }
}
