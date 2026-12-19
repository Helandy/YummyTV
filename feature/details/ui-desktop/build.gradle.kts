plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:details:presentation"))
    implementation(project(":feature:details:api"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
    testImplementation(libs.kotlin.test)
}
