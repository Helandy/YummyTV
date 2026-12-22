plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.feature.playersetup.presentation"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:error:api"))
    implementation(project(":core:model"))
    api(project(":core:mvi"))
    implementation(project(":core:navigation"))
    implementation(project(":core:preferences"))
    implementation(project(":feature:settings:api"))

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(project(":core:testing"))
}
