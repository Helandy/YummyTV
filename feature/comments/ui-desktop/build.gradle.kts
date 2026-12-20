plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:comments:api"))
    implementation(project(":core:model"))
    implementation(project(":core:paging"))
    implementation(project(":feature:comments:domain"))
    implementation(project(":feature:comments:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
