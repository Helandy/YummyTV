plugins {
    id("yummytv.jvm.library")
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:fenix:domain"))
    implementation(project(":core:common"))
    implementation(project(":core:network:transport"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test.network)
}
