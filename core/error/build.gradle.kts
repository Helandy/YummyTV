plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.error"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:error:api"))

    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))
}
