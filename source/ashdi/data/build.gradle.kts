plugins {
    id("yummytv.jvm.library")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":source:ashdi:domain"))
    implementation(project(":core:common"))
    implementation(project(":core:network:transport"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.ktor.client.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test.network)
}
