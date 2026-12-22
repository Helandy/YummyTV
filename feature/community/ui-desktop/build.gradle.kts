plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:community:api"))
    implementation(project(":feature:community:presentation"))
    implementation(project(":feature:messages:presentation"))
    implementation(project(":core:model"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
