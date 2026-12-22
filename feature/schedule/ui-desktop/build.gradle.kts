plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:schedule:api"))
    implementation(project(":core:model"))
    implementation(project(":feature:schedule:presentation"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":feature:schedule:domain"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
}
