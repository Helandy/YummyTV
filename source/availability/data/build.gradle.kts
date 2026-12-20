plugins {
    id("yummytv.jvm.library")
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(project(":core:common"))
    implementation(libs.koinCore)
    implementation(project(":source:availability:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:network:transport"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test.network)
    testImplementation(libs.ktor.client.contentNegotiation)
    testImplementation(libs.ktor.serialization.kotlinxJson)
}
