plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:library:presentation"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":feature:library:domain"))
    implementation(project(":feature:home:domain"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
    testImplementation(libs.kotlin.test)
}
