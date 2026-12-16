plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.featuretoggle"
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    api(project(":core:common"))
    implementation(libs.koinCore)
    implementation(project(":core:analytics"))
    implementation(project(":core:utils"))

    implementation(libs.varioqub.config)
    implementation(libs.varioqub.appmetrica.adapter)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.kotlinx.coroutines.android)
}
