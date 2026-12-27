plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":core:model"))
    implementation(project(":feature:watch-later:api"))
    implementation(project(":feature:watch-later:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
}
