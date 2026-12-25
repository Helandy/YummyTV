plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:reviews:api"))
    implementation(project(":core:paging"))
    implementation(project(":core:model"))
    implementation(libs.androidx.paging.compose)
    implementation(project(":core:common"))
    implementation(project(":feature:reviews:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(project(":feature:reviews:domain"))
}
