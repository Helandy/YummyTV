plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.source.movy.data"
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:availability:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:preferences"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:player:domain"))
    implementation(project(":feature:player:extractor"))

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.org.json)
    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
