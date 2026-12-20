plugins {
    id("yummytv.jvm.library")
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:model"))
    implementation(project(":core:network:transport"))
    implementation(project(":feature:details:domain"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
