plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:library:api"))
    implementation(project(":feature:details:api"))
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
    testImplementation(libs.kotlinx.collections.immutable)
    testImplementation(libs.kotlin.test)
}
