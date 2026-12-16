plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.error"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:error:api"))

    implementation(project(":core:analytics"))
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))

    implementation(libs.ktor.client.core)
    implementation(libs.kotlinx.serialization.json)
}
