plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(libs.coil.compose)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:update:api"))
    implementation(project(":core:model"))
    implementation(project(":core:preferences:api"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
